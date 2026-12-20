import React, { createContext, useContext, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { farmerService } from '../services/farmerService';
import { useAuth } from './AuthContext';
import { speakText } from '../utils/speech';

const STORAGE_KEY = 'agrinexus_low_literacy';
const AccessibilityContext = createContext(null);

export const AccessibilityProvider = ({ children }) => {
  const { user, isAuthenticated } = useAuth();
  const [lowLiteracyMode, setLowLiteracyMode] = useState(() => {
    try {
      return localStorage.getItem(STORAGE_KEY) === '1';
    } catch {
      return false;
    }
  });

  useEffect(() => {
    if (!isAuthenticated || user?.role !== 'FARMER') return;
    let active = true;
    farmerService
      .getProfile()
      .then((profile) => {
        if (!active || profile == null) return;
        if (typeof profile.lowLiteracyMode === 'boolean') {
          setLowLiteracyMode(profile.lowLiteracyMode);
          try {
            localStorage.setItem(STORAGE_KEY, profile.lowLiteracyMode ? '1' : '0');
          } catch {
            // Ignore storage restriction
          }
        }
      })
      .catch(() => {
        // Keep local preference if offline
      });
    return () => {
      active = false;
    };
  }, [isAuthenticated, user?.id, user?.role]);

  const toggleLowLiteracyMode = async () => {
    const next = !lowLiteracyMode;
    setLowLiteracyMode(next);
    try {
      localStorage.setItem(STORAGE_KEY, next ? '1' : '0');
    } catch {
      // Ignore storage restriction
    }
    if (isAuthenticated && user?.role === 'FARMER') {
      try {
        await farmerService.updatePreferences({ lowLiteracyMode: next });
      } catch {
        // Local toggle already saved
      }
    }
  };

  return (
    <AccessibilityContext.Provider
      value={{
        lowLiteracyMode,
        setLowLiteracyMode,
        toggleLowLiteracyMode,
      }}
    >
      <div className={lowLiteracyMode ? 'agrinexus-simple-mode' : ''}>{children}</div>
    </AccessibilityContext.Provider>
  );
};

export const useAccessibility = () => {
  const ctx = useContext(AccessibilityContext);
  if (!ctx) {
    return { lowLiteracyMode: false, toggleLowLiteracyMode: () => {}, setLowLiteracyMode: () => {} };
  }
  return ctx;
};

/**
 * Long-press (>= 550ms) reads the card text aloud without interrupting normal taps/clicks.
 */
export const useLongPressSpeak = (text, delayMs = 550) => {
  const { i18n } = useTranslation();
  const timerRef = useRef(null);
  const longPressedRef = useRef(false);

  const start = () => {
    if (!text) return;
    longPressedRef.current = false;
    clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => {
      longPressedRef.current = true;
      speakText({ text, lang: i18n.language || 'en' });
    }, delayMs);
  };

  const cancel = () => {
    clearTimeout(timerRef.current);
  };

  const consumeIfLongPressed = (e) => {
    if (longPressedRef.current) {
      e?.preventDefault?.();
      e?.stopPropagation?.();
      longPressedRef.current = false;
      return true;
    }
    return false;
  };

  return {
    handlers: {
      onPointerDown: start,
      onPointerUp: cancel,
      onPointerLeave: cancel,
      onPointerCancel: cancel,
    },
    consumeIfLongPressed,
  };
};
