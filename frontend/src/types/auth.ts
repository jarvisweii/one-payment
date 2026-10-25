export type UserRole = 'ADMIN' | 'OPERATOR';

export interface AuthUser {
  id: string;
  username: string;
  name: string;
  role: UserRole;
}

export interface LoginResult {
  token: string;
  user: AuthUser;
}
