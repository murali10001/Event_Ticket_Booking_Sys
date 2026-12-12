import { apiRequest } from './apiClient';

export function registerUser({ email, password, fullName, age, phoneNumber }) {
  return apiRequest('/api/auth/register', {
    method: 'POST',
    body: {
      email,
      password,
      fullName,
      age: Number(age),
      phoneNumber,
    },
  });
}

export function verifyEmail(token) {
  const encoded = encodeURIComponent(token);
  return apiRequest(`/api/auth/verify?token=${encoded}`, {
    method: 'GET',
  });
}

export function loginUser({ email, password }) {
  return apiRequest('/api/auth/login', {
    method: 'POST',
    body: { email, password },
  });
}
