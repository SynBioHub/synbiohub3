package com.synbiohub.sbh3.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.synbiohub.sbh3.dao.SparqlService;
import com.synbiohub.sbh3.dto.UserRegistrationDTO;
import com.synbiohub.sbh3.exceptions.LoginFailedException;
import com.synbiohub.sbh3.repo.SparqlRepository;
import com.synbiohub.sbh3.security.customsecurity.JwtService;
import com.synbiohub.sbh3.security.model.Role;
import com.synbiohub.sbh3.security.model.User;
import com.synbiohub.sbh3.security.repo.AuthRepository;
import com.synbiohub.sbh3.security.repo.UserRepository;
import com.synbiohub.sbh3.sparql.SPARQLQuery;
import com.synbiohub.sbh3.utils.ConfigUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.stream.Collectors;

import com.synbiohub.sbh3.dto.UserDto;
import com.synbiohub.sbh3.exceptions.RegistrationFailedException;
import com.synbiohub.sbh3.mapper.UserMapper;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private static final int JWT_SECRET_BYTES = 48;

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthRepository authRepository;
    private final SparqlRepository sparqlRepository;
    private final SparqlService sparqlService;
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    // TODO: do we want to use an authrepository to store the jwt?
    public String login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElse(userRepository.findByUsername(email).orElse(null));

        return Optional.ofNullable(user)
                .filter(u -> passwordEncoder.matches(password, u.getPassword()))
                .map(u -> jwtService.generateToken(u))
                .orElseThrow(() -> new LoginFailedException("Login failed"));
    }

    /**
     * Helper function for registering a new user.
     * 
     * @param userRegistrationDTO
     * @return
     */
    public String register(UserRegistrationDTO userRegistrationDTO) {
        if (!verifyPasswords(userRegistrationDTO.getPassword1(), userRegistrationDTO.getPassword2())) {
            throw new RegistrationFailedException("Passwords do not match.");
        }
        // TODO: check for username and email uniqueness
        Role role = userRegistrationDTO.getRole() != null ? userRegistrationDTO.getRole() : Role.USER;
        var user = User
                .builder()
                .username(userRegistrationDTO.getUsername())
                .name(userRegistrationDTO.getName())
                .email(userRegistrationDTO.getEmail())
                .affiliation(userRegistrationDTO.getAffiliation())
                .password(passwordEncoder.encode(userRegistrationDTO.getPassword1()))
                .role(role)
                .build();
        applyRoleFlags(user, role);
        user.setGraphUri(userGraphUri(user.getUsername()));
        userRepository.save(user);
        return "User registered successfully";
    }

    /**
     * Builds {@code <instancePrefix>user/<username>} using the configured instance
     * URI prefix ({@code uriPrefix}, then {@code graphPrefix}), matching other
     * services such as {@link AdminService#createNewUser}.
     */
    private String userGraphUri(String username) {
        try {
            String prefix = null;
            JsonNode uriPrefix = ConfigUtil.get("uriPrefix");
            if (uriPrefix != null && !uriPrefix.isNull()) {
                String text = uriPrefix.asText("").trim();
                if (!text.isEmpty()) {
                    prefix = text;
                }
            }
            if (prefix == null || prefix.isEmpty()) {
                JsonNode graphPrefix = ConfigUtil.get("graphPrefix");
                if (graphPrefix != null && !graphPrefix.isNull()) {
                    prefix = graphPrefix.asText("").trim();
                }
            }
            if (prefix == null || prefix.isEmpty()) {
                throw new RegistrationFailedException("Instance URI prefix is not configured.");
            }
            if (!prefix.endsWith("/")) {
                prefix = prefix + "/";
            }
            return prefix + "user/" + username;
        } catch (RegistrationFailedException e) {
            throw e;
        } catch (IOException e) {
            throw new RegistrationFailedException("Unable to resolve graph URI for user.");
        }
    }

    /**
     * Keep {@code isAdmin}/{@code isCurator}/{@code isMember} in sync with the
     * single {@link Role} enum (UI checkboxes are mutually exclusive).
     */
    public static void applyRoleFlags(User user, Role role) {
        if (user == null) {
            return;
        }
        Role effective = role != null ? role : Role.USER;
        user.setRole(effective);
        user.setIsAdmin(effective == Role.ADMIN);
        user.setIsCurator(effective == Role.CURATOR);
        user.setIsMember(effective == Role.USER);
    }

    /**
     * Sets a new password using a JWT issued for password reset (see
     * {@link JwtService#generatePasswordResetToken}).
     * Invalidates stored session auth for that user.
     */
    public void setNewPasswordWithToken(String token, String password1, String password2) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is required.");
        }
        if (password1 == null || password2 == null || password1.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (!verifyPasswords(password1, password2)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        String username = jwtService.validatePasswordResetTokenAndGetUsername(token.trim());
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset link."));
        user.setPassword(passwordEncoder.encode(password1));
        userRepository.save(user);
        authRepository.findByName(username).ifPresent(authRepository::delete);
    }

    /**
     * Issues a password-reset JWT for {@code username}, or {@code null} if no such
     * user (for forgot-password flows).
     */
    public String generatePasswordResetTokenForUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return userRepository.findByUsername(username.trim())
                .map(jwtService::generatePasswordResetToken)
                .orElse(null);
    }

    /**
     * Sends a password-reset email (generic success message whether user exists or
     * not).
     */
    public String requestPasswordReset(String email) throws IOException {
        if (email == null || email.isBlank() || !isValidEmail(email.trim())) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        String normalizedEmail = email.trim();
        String genericMessage = "If an account exists for that email, a password reset link has been sent.";

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (user == null) {
            return genericMessage;
        }

        String token = generatePasswordResetTokenForUsername(user.getUsername());
        if (token == null || token.isBlank()) {
            return genericMessage;
        }

        String resetLink = buildResetPasswordLink(token);
        sendTransactionalEmail(
                normalizedEmail,
                "SynBioHub password reset",
                "A request was made to reset your SynBioHub password.\n\n"
                        + "Use the following link to set a new password:\n"
                        + resetLink + "\n\n"
                        + "If you did not request this change, you can ignore this email.");
        return genericMessage;
    }

    /**
     * Emails an admin-created user a link to set their password.
     * Throws if mail is not configured or the provider rejects the send.
     */
    public void sendAccountInviteEmail(String username, String email) throws IOException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (email == null || email.isBlank() || !isValidEmail(email.trim())) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        String token = generatePasswordResetTokenForUsername(username.trim());
        if (token == null || token.isBlank()) {
            throw new IOException("Unable to issue password setup token.");
        }
        String setupLink = buildResetPasswordLink(token);
        sendTransactionalEmail(
                email.trim(),
                "Set your SynBioHub password",
                "An administrator created a SynBioHub account for you.\n\n"
                        + "Use the following link to set your password:\n"
                        + setupLink + "\n\n"
                        + "If you did not expect this email, you can ignore it.");
    }

    private void sendTransactionalEmail(String toAddress, String subject, String body) throws IOException {
        String[] mailCreds = resolveMailCredentials();
        String apiKey = mailCreds[0];
        String fromAddress = mailCreds[1];

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> payload = new HashMap<>();
        payload.put("from", fromAddress);
        payload.put("to", List.of(toAddress));
        payload.put("subject", subject);
        payload.put("text", body);

        ResponseEntity<String> response = sparqlRepository.postJson(
                "https://api.resend.com/emails", payload, String.class, headers);
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IOException("Resend rejected email with status "
                    + response.getStatusCode().value());
        }
    }

    /** @return [apiKey, fromAddress] for Resend */
    private String[] resolveMailCredentials() throws IOException {
        JsonNode mailConfig = ConfigUtil.get("mail");
        String resendConfigApiKey = mailConfig != null ? mailConfig.path("resendApiKey").asText("").trim() : "";
        // Legacy SendGrid-named field still accepted if present in older local configs.
        String legacyApiKey = mailConfig != null ? mailConfig.path("sendgridApiKey").asText("").trim() : "";
        String mailApiKey = System.getenv("RESEND_API_KEY");
        if (mailApiKey == null || mailApiKey.isBlank()) {
            mailApiKey = !resendConfigApiKey.isEmpty() ? resendConfigApiKey : legacyApiKey;
        }
        String fromAddress = mailConfig != null ? mailConfig.path("fromAddress").asText("").trim() : "";
        if (mailApiKey.isEmpty() || fromAddress.isEmpty()) {
            throw new IOException("Mail settings are not configured.");
        }
        return new String[] { mailApiKey, fromAddress };
    }

    private String buildResetPasswordLink(String token) throws IOException {
        // Prefer the Next.js UI base so /change-password opens in the frontend;
        // instanceUrl is often the API host in split local/deploy setups.
        String base = textOrEmpty(ConfigUtil.get("frontendURL"));
        if (base.isEmpty()) {
            base = textOrEmpty(ConfigUtil.get("instanceUrl"));
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.isEmpty()) {
            base = "http://localhost:3000";
        }
        return base + "/change-password?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    private static String textOrEmpty(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        return node.asText("").trim();
    }

    /**
     * This function checks if the inputted string is a valid email address.
     *
     * @param email
     * @return
     */
    public boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\." +
                "[a-zA-Z0-9_+&*-]+)*@" +
                "(?:[a-zA-Z0-9-]+\\.)+[a-z" +
                "A-Z]{2,17}$";

        Pattern pat = Pattern.compile(emailRegex);
        if (email == null)
            return false;
        return pat.matcher(email).matches();
    }

    // from (1/20/26)
    public User getUserProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            if (auth.getPrincipal() instanceof User) {
                User user = (User) auth.getPrincipal();
                // reload from DB to ensure it's fresh
                User fresh = userRepository.findByUsername(user.getUsername()).orElse(null);
                if (fresh != null) {
                    // Derive checkbox flags from role so /profile matches admin UI gating
                    // even for users created before isAdmin/isCurator/isMember were synced.
                    applyRoleFlags(fresh, fresh.getRole());
                }
                return fresh;
            }
        }
        return null;
    }

    // from (1/20/26)
    public User updateUserProfile(Map<String, String> allParams) throws Exception {
        User existingUser = getUserProfile();
        if (existingUser == null) {
            throw new Exception("User not found");
        }

        updateUserFields(existingUser, allParams);

        // Save the changes to the database. the GET will always pull from this DB
        return userRepository.save(existingUser);
    }

    public String setupInstance(Map<String, Object> allParams) {
        return setupInstance(allParams, null);
    }

    public String setupInstance(Map<String, Object> allParams, MultipartFile logo) {
        String fileName = "config.local.json";
        String workingDirectory = System.getProperty("user.dir") + "/data";
        File file = new File(workingDirectory + File.separator + fileName);

        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        // Ensure jwtSecret is available before registration, which may trigger JWT
        // usage.
        allParams.put("jwtSecret", generateJwtSecret());

        // Seed URI prefixes into live config before register() so the admin user's
        // graphUri matches the setup uriPrefix (config.local.json is written after).
        applySetupUriPrefixes(allParams);

        UserRegistrationDTO userRegistrationDTO = UserRegistrationDTO
                .builder()
                .username((String) allParams.get("userName"))
                .name((String) allParams.get("userFullName"))
                .affiliation((String) allParams.get("affiliation"))
                .email((String) allParams.get("userEmail"))
                .password1((String) allParams.get("userPassword"))
                .password2((String) allParams.get("userPasswordConfirm"))
                .role(Role.ADMIN)
                .build();
        register(userRegistrationDTO);

        allParams.remove("userName");
        allParams.remove("userFullName");
        allParams.remove("affiliation");
        allParams.remove("userEmail");
        allParams.remove("userPassword");
        allParams.remove("userPasswordConfirm");

        try {
            if (file.createNewFile()) {
                allParams.put("sparqlEndpoint", "http://virtuoso3:8890/sparql");
                allParams.put("graphStoreEndpoint", "http://virtuoso3:8890/sparql-graph-crud-auth/");
                allParams.put("firstLaunch", false);
                allParams.put("version", 1);
                allParams.put("isSynBioHub3", true);
                Map<String, String> wor = new HashMap<>();
                wor.put("https://synbiohub.org", "http://localhost:6789");
                allParams.put("webOfRegistries", wor);// TODO: Make sure web of registries is correct
                Map<String, Object> themeParams = new HashMap<>();
                themeParams.put("default", allParams.get("color"));
                allParams.put("themeParameters", themeParams);
                allParams.remove("color");
                ObjectMapper objectMapper = new ObjectMapper();
                objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
                ObjectWriter writer = objectMapper.writerWithDefaultPrettyPrinter();
                String json = writer.writeValueAsString(allParams);
                FileWriter fw = new FileWriter(file.getAbsoluteFile());
                BufferedWriter bw = new BufferedWriter(fw);
                bw.write(json);
                bw.close();
                ConfigUtil.refreshLocalJson();
                if (logo != null && !logo.isEmpty()) {
                    saveInstanceLogo(logo);
                }
                log.info("Setup successful!");
                return "Setup Successful";
            } else {
                log.info("Local file already exists. Setup proceeds.");
                return "File already exists!";
            }
        } catch (IOException e) {
            log.error("Setup failed.");
            return "Failed to create file!";
        }
    }

    private void saveInstanceLogo(MultipartFile logo) throws IOException {
        if (logo == null || logo.isEmpty()) {
            throw new IllegalArgumentException("Logo file is required.");
        }

        String contentType = logo.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Logo must be an image file.");
        }

        String encodedLogo = Base64.getEncoder().encodeToString(logo.getBytes());
        String dataUri = "data:" + contentType + ";base64," + encodedLogo;
        ConfigUtil.set(ConfigUtil.getLocaljson(), "instanceLogo", dataUri);
        ConfigUtil.refreshLocalJson();
    }

    private String generateJwtSecret() {
        byte[] bytes = new byte[JWT_SECRET_BYTES];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Compares a part to see if it matches a user's graph.
     * The user's graph is the default graph + "/user" + their username.
     * 
     * @return True if it matches, false otherwise.
     */
    public Boolean isOwnedBy(String topLevelUri) throws IOException {
        SPARQLQuery query = new SPARQLQuery("src/main/java/com/synbiohub/sbh3/sparql/GetOwnedBy.sparql");
        String graphUri = sparqlService.resolveGraphUriForTopLevel(topLevelUri);
        String results = sparqlService.read(sparqlService.getExplorerUrl(),
                graphUri,
                query.loadTemplate(Collections.singletonMap("topLevel", topLevelUri)));
        ArrayList<String> owners = new ArrayList<>();
        try {
            var mapper = new ObjectMapper();
            JsonNode rawTree = mapper.readTree(results);
            for (JsonNode node : rawTree.get("results").get("bindings")) {
                for (Iterator<Map.Entry<String, JsonNode>> it = node.fields(); it.hasNext();) {
                    Map.Entry<String, JsonNode> subNode = it.next();
                    owners.add(subNode.getValue().get("value").asText());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return owners.contains(ConfigUtil.get("graphPrefix").asText() + "user/"
                + SecurityContextHolder.getContext().getAuthentication().getName());
    }

    private void updateUserFields(User user, Map<String, String> allParams) {
        if (allParams.get("name") != null) {
            user.setName(allParams.get("name"));
        }
        if (allParams.get("email") != null) {
            user.setEmail(allParams.get("email"));
        }
        if (allParams.get("affiliation") != null) {
            user.setAffiliation(allParams.get("affiliation"));
        }
    }

    private Boolean verifyPasswords(String password1, String password2) {
        return password1.equals(password2);
    }

    /**
     * Normalizes setup {@code uriPrefix} and mirrors it onto {@code graphPrefix} /
     * {@code databasePrefix}, then updates in-memory local config so
     * {@link #register} can resolve the instance prefix before the config file is
     * written.
     */
    private void applySetupUriPrefixes(Map<String, Object> allParams) {
        Object raw = allParams.get("uriPrefix");
        if (!(raw instanceof String) || ((String) raw).isBlank()) {
            return;
        }
        String uriPrefix = ((String) raw).trim();
        if (!uriPrefix.endsWith("/")) {
            uriPrefix = uriPrefix + "/";
        }
        String defaultGraph = uriPrefix.endsWith("/")
                ? uriPrefix + "public"
                : uriPrefix + "/public";
        // Prefer explicit setup defaultGraph when provided.
        Object rawDefaultGraph = allParams.get("defaultGraph");
        if (rawDefaultGraph instanceof String && !((String) rawDefaultGraph).isBlank()) {
            defaultGraph = ((String) rawDefaultGraph).trim();
        }

        allParams.put("uriPrefix", uriPrefix);
        allParams.putIfAbsent("graphPrefix", uriPrefix);
        allParams.putIfAbsent("databasePrefix", uriPrefix);
        allParams.put("defaultGraph", defaultGraph);

        JsonNode local = ConfigUtil.getLocaljson();
        if (local instanceof ObjectNode objectNode) {
            objectNode.put("uriPrefix", uriPrefix);
            objectNode.put("defaultGraph", defaultGraph);
            if (!objectNode.has("graphPrefix") || objectNode.get("graphPrefix").asText("").isBlank()) {
                objectNode.put("graphPrefix", uriPrefix);
            }
            if (!objectNode.has("databasePrefix") || objectNode.get("databasePrefix").asText("").isBlank()) {
                objectNode.put("databasePrefix", uriPrefix);
            }
        }
    }

    public User createUser(User user) {
        return userRepository.save(user);
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserMapper.INSTANCE::toDto)
                .collect(Collectors.toList());
    }

    public User getUserById(Long id) {
        if (id == null) {
            return null;
        }
        return userRepository.findAll().stream()
                .filter(user -> id.equals(user.getId()))
                .findFirst()
                .orElse(null);
    }

    public void deleteUser(User user) {
        userRepository.delete(user);
    }

    public Set<User> connect(String dbName) {
        Connection conn = null;
        ResultSet resultSet = null;
        Set<User> users = new HashSet<>();
        try {
            // db parameters
            String url = "jdbc:sqlite:" + dbName;
            // create a connection to the database
            conn = DriverManager.getConnection(url);

            System.out.println("Connection to SQLite has been established.");

            PreparedStatement statement = conn.prepareStatement("SELECT * FROM user");
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                User user = User.builder()
                        .id((long) resultSet.getInt("id"))
                        .name(resultSet.getString("name"))
                        .username(resultSet.getString("username"))
                        .email(resultSet.getString("email"))
                        .affiliation(resultSet.getString("affiliation"))
                        .password("{salt}" + resultSet.getString("password"))
                        .role(Role.USER)
                        .build();
                users.add(user);
            }

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        } finally {
            try {
                if (resultSet != null) {
                    resultSet.close();
                }
            } catch (SQLException ex) {
                System.out.println(ex.getMessage());
            }
            try {
                if (conn != null) {
                    conn.close();
                }
            } catch (SQLException ex) {
                System.out.println(ex.getMessage());
            }
        }
        return users;
    }

    public int getSynBioHubVersion() throws IOException {
        JsonNode flag = ConfigUtil.get("isSynBioHub3");
        if (flag == null || flag.isNull()) {
            ConfigUtil.set(ConfigUtil.getLocaljson(), "isSynBioHub3", true);
            return 3;
        }
        return flag.asBoolean(false) ? 3 : 1;
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElse(null);
    }
}
