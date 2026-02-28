import api from './client';
import type { Location, Transportation, Route, AuthResponse } from '../types';

// Auth
export const login = (username: string, password: string) =>
  api.post<AuthResponse>('/auth/login', { username, password });

// Locations
export const getLocations = () => api.get<Location[]>('/locations');
export const getLocation = (id: number) => api.get<Location>(`/locations/${id}`);
export const createLocation = (data: Omit<Location, 'id'>) => api.post<Location>('/locations', data);
export const updateLocation = (id: number, data: Omit<Location, 'id'>) => api.put<Location>(`/locations/${id}`, data);
export const deleteLocation = (id: number) => api.delete(`/locations/${id}`);

// Transportations
export const getTransportations = () => api.get<Transportation[]>('/transportations');
export const getTransportation = (id: number) => api.get<Transportation>(`/transportations/${id}`);
export const createTransportation = (data: {
  originLocationId: number;
  destinationLocationId: number;
  transportationType: string;
  operatingDays: number[];
}) => api.post<Transportation>('/transportations', data);
export const updateTransportation = (id: number, data: {
  originLocationId: number;
  destinationLocationId: number;
  transportationType: string;
  operatingDays: number[];
}) => api.put<Transportation>(`/transportations/${id}`, data);
export const deleteTransportation = (id: number) => api.delete(`/transportations/${id}`);

// Routes
export const searchRoutes = (origin: string, destination: string, date: string) =>
  api.get<Route[]>('/routes', { params: { origin, destination, date } });
