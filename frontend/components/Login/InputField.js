import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import styles from '../../styles/login.module.css';

export default function InputField(properties) {
  const inputClasses = [styles.input];
  if (properties.readOnly) inputClasses.push(styles.readonlyInput);
  if (properties.required) inputClasses.push(styles.requiredInput);
  const inputClassName = inputClasses.join(' ');
  const theme =
    typeof window !== 'undefined'
      ? JSON.parse(localStorage.getItem('theme')) || {}
      : {};
  const primaryColor =
    theme?.themeParameters?.[0]?.value ||
    theme?.themeParameters?.default ||
    '#465775';

  return (
    <div className={styles.inputcontainer}>
      <div className={styles.inputiconcontainer}>
        <FontAwesomeIcon
          icon={properties.icon}
          size="1x"
          color={`${properties.highlight ? '#84DCCF' : '#00A1E4'}`}
        />
      </div>
      <input
        value={properties.value}
        onChange={event => properties.onChange(event)}
        onKeyPress={event => properties.onKeyPress && properties.onKeyPress(event)}
        className={inputClassName}
        placeholder={properties.placeholder}
        type={properties.type}
        ref={properties.inputRef}
        readOnly={properties.readOnly}
        disabled={properties.disabled}
        required={properties.required}
        pattern={properties.pattern}
        title={properties.title}
        maxLength={properties.maxLength}
      />
      {properties.required && (
        <span
          className={styles.requiredMark}
          style={{ color: primaryColor }}
          aria-hidden="true"
          title="Required"
        >
          *
        </span>
      )}
    </div>
  );
}
