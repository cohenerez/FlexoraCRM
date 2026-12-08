// src/auth/roles.js
export const ROLE_ADMIN = 'ROLE_ADMIN';

export function hasRole(user, role) {
  return Boolean(user && Array.isArray(user.roles) && user.roles.includes(role));
}

export function isAdmin(user) {
  return hasRole(user, ROLE_ADMIN);
}
