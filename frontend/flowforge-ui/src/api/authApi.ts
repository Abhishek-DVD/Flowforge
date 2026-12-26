import api from "./axios";

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  userId: string;
  email: string;
  fullName: string;
  accessToken: string;
  tokenType: string;
}

export const loginUser = async (request: LoginRequest) => {
  const response = await api.post<AuthResponse>(
    "/api/auth/login",
    request
  );

  return response.data;
};
