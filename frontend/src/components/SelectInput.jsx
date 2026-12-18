import { useEffect, useRef, useState } from 'react';
import Select from 'react-select';

const accent = '#7571f9';

/**
 * react-select styled like the rest of the forms (Bootstrap inputs, purple accent).
 *
 * options: [{ value, label }]; value: the selected option's value as a string ('' for none).
 * onChange(value) receives the new value as a string.
 * The menu is rendered on <body>, so it is not clipped by drawers or scrolling tables.
 * required: a hidden input takes part in the browser's form check. When it fails, the select shows its own
 * message and takes the focus (the browser would otherwise point its bubble at the hidden input).
 */
export default function SelectInput({
  inputId, options, value, onChange, placeholder = 'Select…', required = false, disabled = false,
  searchable = true, size = '', ariaLabel, noOptionsMessage,
}) {
  const selected = options.find((o) => String(o.value) === String(value ?? '')) || null;
  const small = size === 'sm';
  const [invalid, setInvalid] = useState(false);
  const selectRef = useRef(null);

  useEffect(() => { if (selected) setInvalid(false); }, [selected]);

  return (
    <div className="cms-select-wrap">
      <Select
        ref={selectRef}
        inputId={inputId}
        aria-invalid={invalid || undefined}
        aria-errormessage={invalid && inputId ? `${inputId}-error` : undefined}
        aria-label={ariaLabel}
        classNamePrefix="cms-select"
        options={options}
        value={selected}
        onChange={(option) => onChange(option ? String(option.value) : '')}
        placeholder={placeholder}
        isDisabled={disabled}
        isSearchable={searchable}
        noOptionsMessage={noOptionsMessage || (({ inputValue }) => (inputValue ? 'No matches' : 'No options'))}
        menuPortalTarget={typeof document !== 'undefined' ? document.body : null}
        menuPlacement="auto"
        styles={{
          control: (base, state) => ({
            ...base,
            minHeight: small ? 31 : 38,
            borderRadius: small ? 6 : 8,
            backgroundColor: state.isDisabled ? '#e9ecef' : 'var(--bs-body-bg, #fff)',
            borderColor: invalid ? 'var(--bs-form-invalid-border-color, #dc3545)' : state.isFocused ? '#b9b7fc' : 'var(--bs-border-color, #dee2e6)',
            boxShadow: state.isFocused
              ? (invalid ? '0 0 0 .2rem rgba(220, 53, 69, .2)' : '0 0 0 .2rem rgba(117, 113, 249, .2)')
              : 'none',
            fontSize: small ? '.875rem' : '1rem',
            '&:hover': { borderColor: state.isFocused ? '#b9b7fc' : '#c9cbd6' },
          }),
          valueContainer: (base) => ({ ...base, padding: small ? '0 8px' : '2px 12px' }),
          indicatorSeparator: () => ({ display: 'none' }),
          dropdownIndicator: (base, state) => ({
            ...base, padding: small ? 4 : 8, color: state.isFocused ? accent : '#6c757d', '&:hover': { color: accent },
          }),
          placeholder: (base) => ({ ...base, color: '#6c757d' }),
          singleValue: (base) => ({ ...base, color: 'var(--cms-text, #3a3f4b)' }),
          input: (base) => ({ ...base, color: 'var(--cms-text, #3a3f4b)' }),
          menuPortal: (base) => ({ ...base, zIndex: 1065 }), // above drawers (1055), below alerts (1060+)
          menu: (base) => ({ ...base, borderRadius: 8, overflow: 'hidden', boxShadow: '0 10px 30px rgba(0,0,0,.12)' }),
          option: (base, state) => ({
            ...base,
            fontSize: small ? '.875rem' : '.95rem',
            backgroundColor: state.isSelected ? accent : state.isFocused ? '#eeedfe' : 'transparent',
            color: state.isSelected ? '#fff' : 'inherit',
            '&:active': { backgroundColor: state.isSelected ? accent : '#dcdafd' },
          }),
        }}
      />
      {required && (
        <input
          className="cms-select-required"
          tabIndex={-1}
          autoComplete="off"
          aria-hidden="true"
          value={selected ? String(selected.value) : ''}
          onChange={() => {}}
          onInvalid={(e) => {
            e.preventDefault(); // no browser bubble on the hidden input; the message below replaces it
            setInvalid(true);
            setTimeout(() => selectRef.current?.focus(), 0);
          }}
          required
        />
      )}
      {invalid && <div id={inputId ? `${inputId}-error` : undefined} className="invalid-feedback d-block">Please choose an option.</div>}
    </div>
  );
}
