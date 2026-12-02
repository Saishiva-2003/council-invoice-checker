import { createContext, useContext, useState, type ReactNode } from 'react';

// The clerk's name is recorded on every upload, edit and decision (audit trail).
// There is no login in this prototype, so it is typed once and remembered in this browser.

const STORAGE_KEY = 'invoice-checker.clerk-name';

function readStoredName(): string {
  try {
    return window.localStorage.getItem(STORAGE_KEY) ?? '';
  } catch {
    return '';
  }
}

interface ClerkContextValue {
  name: string;
  setName: (name: string) => void;
}

const ClerkContext = createContext<ClerkContextValue | null>(null);

export function ClerkProvider({ children }: { children: ReactNode }) {
  const [name, setNameState] = useState<string>(readStoredName);

  const setName = (value: string) => {
    setNameState(value);
    try {
      window.localStorage.setItem(STORAGE_KEY, value);
    } catch {
      // storage unavailable (private mode); the name still works for this session
    }
  };

  return <ClerkContext.Provider value={{ name, setName }}>{children}</ClerkContext.Provider>;
}

export function useClerk(): ClerkContextValue {
  const value = useContext(ClerkContext);
  if (!value) {
    throw new Error('useClerk must be used inside ClerkProvider');
  }
  return value;
}
