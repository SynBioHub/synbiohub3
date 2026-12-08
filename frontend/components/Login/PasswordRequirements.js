import { faCheck, faTimes } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import styles from '../../styles/login.module.css';

export const PASSWORD_RULES = [
  {
    id: 'length',
    label: 'At least 8 characters',
    test: password => password.length >= 8
  },
  {
    id: 'uppercase',
    label: 'At least 1 uppercase letter',
    test: password => /[A-Z]/.test(password)
  },
  {
    id: 'lowercase',
    label: 'At least 1 lowercase letter',
    test: password => /[a-z]/.test(password)
  },
  {
    id: 'number',
    label: 'At least 1 number',
    test: password => /[0-9]/.test(password)
  },
  {
    id: 'special',
    label: 'At least 1 special character',
    test: password => /[^A-Za-z0-9]/.test(password)
  }
];

export function isPasswordValid(password) {
  if (typeof password !== 'string') return false;
  return PASSWORD_RULES.every(rule => rule.test(password));
}

function RequirementRow({ met, label }) {
  return (
    <li
      className={`${styles.requirementItem} ${
        met ? styles.requirementMet : styles.requirementUnmet
      }`}
    >
      <FontAwesomeIcon
        icon={met ? faCheck : faTimes}
        className={styles.requirementIcon}
      />
      <span>{label}</span>
    </li>
  );
}

export default function PasswordRequirements({ password }) {
  const value = password || '';
  return (
    <ul className={styles.requirementsList} aria-live="polite">
      {PASSWORD_RULES.map(rule => (
        <RequirementRow
          key={rule.id}
          met={rule.test(value)}
          label={rule.label}
        />
      ))}
    </ul>
  );
}

export function PasswordMatchRequirement({ password, confirmPassword }) {
  const matches = Boolean(password) && password === confirmPassword;
  return (
    <ul className={styles.requirementsList} aria-live="polite">
      <RequirementRow met={matches} label="Passwords match" />
    </ul>
  );
}
