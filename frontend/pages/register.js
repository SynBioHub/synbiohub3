import {
  faEnvelope,
  faGlassCheers,
  faLock,
  faSignInAlt,
  faSuitcase,
  faUser
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import Link from 'next/dist/client/link';
import { useRouter } from 'next/router';
import { useEffect, useRef, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';

import InputField from '../components/Login/InputField';
import PasswordRequirements, {
  PasswordMatchRequirement,
  isPasswordValid
} from '../components/Login/PasswordRequirements';
import TopLevel from '../components/TopLevel';
import { isValidEmail } from '../lib/emailValidation';
import { registerUser } from '../redux/actions';
import styles from '../styles/login.module.css';

const USERNAME_PATTERN = /^[a-zA-Z0-9\-_\.~]+$/;

function Register() {
  const loggedIn = useSelector(state => state.user.loggedIn);
  const registerError = useSelector(state => state.user.registerError);
  const registerErrorMessage = useSelector(
    state => state.user.registerErrorMessage
  );

  const dispatch = useDispatch();
  const router = useRouter();

  const [name, setName] = useState('');
  const [username, setUsername] = useState('');
  const [affiliation, setAffiliation] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [validationError, setValidationError] = useState('');

  const usernameInput = useRef();
  const affiliationInput = useRef();
  const emailInput = useRef();
  const passwordInput = useRef();
  const confirmPasswordInput = useRef();

  const next = router.query.next;

  useEffect(() => {
    if (loggedIn) {
      if (next) router.replace(next);
      else router.push('/');
    }
  }, [loggedIn, router, next]);

  const handleSubmit = () => {
    const trimmedName = name.trim();
    const trimmedUsername = username.trim();
    const trimmedAffiliation = affiliation.trim();
    const trimmedEmail = email.trim();

    if (!trimmedUsername) {
      setValidationError('Username is required.');
      return;
    }
    if (trimmedUsername.length > 64) {
      setValidationError('Username must be 64 characters or fewer.');
      return;
    }
    if (!USERNAME_PATTERN.test(trimmedUsername)) {
      setValidationError(
        'Usernames can only contain letters, numbers, and the symbols - _ . ~'
      );
      return;
    }
    if (!trimmedEmail) {
      setValidationError('Email is required.');
      return;
    }
    if (!isValidEmail(trimmedEmail)) {
      setValidationError('Please enter a valid email address.');
      return;
    }
    if (!isPasswordValid(password)) {
      setValidationError(
        'Password must be at least 8 characters and include uppercase, lowercase, a number, and a special character.'
      );
      return;
    }
    if (password !== confirmPassword) {
      setValidationError('Passwords do not match.');
      return;
    }

    setValidationError('');
    dispatch(
      registerUser(
        trimmedName,
        trimmedUsername,
        trimmedAffiliation,
        trimmedEmail,
        password,
        confirmPassword
      )
    );
  };

  const theme = JSON.parse(localStorage.getItem('theme')) || {};
  const allowPublicSignup = theme.allowPublicSignup;
  const primaryColor =
    theme?.themeParameters?.[0]?.value ||
    theme?.themeParameters?.default ||
    '#465775';
  const displayError = validationError || (registerError ? registerErrorMessage : '');

  return (
    <div className={styles.container}>
      <div className={styles.frame}>
        {allowPublicSignup ? (
          <>
            <FontAwesomeIcon
              icon={faGlassCheers}
              size="3x"
              color="#00A1E4"
              className={styles.registericon}
            />
            <h1 className={styles.header}>Create Your Account</h1>
            <div className={styles.intro}>
              Tell us about yourself to get started
            </div>
            {displayError && (
              <div className={styles.warning}>{displayError}</div>
            )}
            <div className={styles.requiredLegend}>
              <span
                className={styles.requiredLegendStar}
                style={{ color: primaryColor }}
              >
                *
              </span>{' '}
              Required
            </div>
            <InputField
              value={name}
              onChange={event => setName(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') usernameInput.current.focus();
              }}
              placeholder="Full name"
              type="text"
              icon={faUser}
              maxLength={64}
            />
            <InputField
              value={username}
              inputRef={usernameInput}
              onChange={event => setUsername(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') affiliationInput.current.focus();
              }}
              placeholder="Username"
              type="text"
              icon={faUser}
              required={true}
              maxLength={64}
              pattern="^[a-zA-Z0-9\-_\.~]+$"
              title="Usernames can contain letters, numbers, and the symbols - _ . ~"
            />
            <InputField
              value={affiliation}
              inputRef={affiliationInput}
              onChange={event => setAffiliation(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') emailInput.current.focus();
              }}
              placeholder="Affiliation"
              type="text"
              icon={faSuitcase}
              maxLength={256}
            />
            <InputField
              value={email}
              inputRef={emailInput}
              onChange={event => setEmail(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') passwordInput.current.focus();
              }}
              placeholder="Email"
              type="email"
              icon={faEnvelope}
              required={true}
              maxLength={128}
            />
            <InputField
              value={password}
              inputRef={passwordInput}
              onChange={event => setPassword(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') confirmPasswordInput.current.focus();
              }}
              placeholder="Password"
              type="password"
              icon={faLock}
              required={true}
            />
            <PasswordRequirements password={password} />
            <InputField
              value={confirmPassword}
              inputRef={confirmPasswordInput}
              onChange={event => setConfirmPassword(event.target.value)}
              onKeyPress={event => {
                if (event.key === 'Enter') {
                  handleSubmit();
                }
              }}
              placeholder="Confirm password"
              type="password"
              icon={faLock}
              required={true}
            />
            <PasswordMatchRequirement
              password={password}
              confirmPassword={confirmPassword}
            />
            <div
              role="button"
              className={styles.submitbutton}
              onClick={handleSubmit}
            >
              <FontAwesomeIcon
                icon={faSignInAlt}
                size="1x"
                className={styles.submiticon}
              />{' '}
              Create Account
            </div>
            <div className={styles.infocontainer}>
              <div className={styles.info}>
                Already have an account?{' '}
                <Link href="/login">
                  <a className={styles.blue}>Sign in</a>
                </Link>
              </div>
            </div>
          </>
        ) : (
          <div className={styles.nosignupmessage}>
            <h1>Public account creation is not allowed at this time.</h1>
          </div>
        )}
      </div>
    </div>
  );
}

export default function RegisterWrapped() {
  return (
    <TopLevel publicPage={true}>
      <Register />
    </TopLevel>
  );
}
