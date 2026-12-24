import React, { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('arogyadesk_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const token = localStorage.getItem('arogyadesk_token');
    if (token && !user) {
      setLoading(true);
      authApi
        .me()
        .then((u) => {
          setUser(u);
          localStorage.setItem('arogyadesk_user', JSON.stringify(u));
        })
        .catch(() => {
          localStorage.removeItem('arogyadesk_token');
          localStorage.removeItem('arogyadesk_user');
          setUser(null);
        })
        .finally(() => setLoading(false));
    }
  }, []);

  const persistAuth = (data) => {
    localStorage.setItem('arogyadesk_token', data.token);
    localStorage.setItem('arogyadesk_user', JSON.stringify(data));
    setUser(data);
    return data;
  };

  const login = async (credentials) => {
    const data = await authApi.login(credentials);
    return persistAuth(data);
  };

  const registerPatient = async (payload) => {
    const data = await authApi.register(payload);
    return persistAuth(data);
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } catch {
      // Ignore network errors on logout
    }
    localStorage.removeItem('arogyadesk_token');
    localStorage.removeItem('arogyadesk_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, registerPatient, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
