import api from './client';
import type { Location, Transportation, Route, AuthResponse, Offer } from '../types';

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
  company?: string;
  price?: number;
}) => api.post<Transportation>('/transportations', data);
export const updateTransportation = (id: number, data: {
  originLocationId: number;
  destinationLocationId: number;
  transportationType: string;
  operatingDays: number[];
  company?: string;
  price?: number;
}) => api.put<Transportation>(`/transportations/${id}`, data);
export const deleteTransportation = (id: number) => api.delete(`/transportations/${id}`);

// Routes
export const searchRoutes = (origin: string, destination: string, date: string) =>
  api.get<Route[]>('/routes', { params: { origin, destination, date } });

// Offers
export const getOffers = () => api.get<Offer[]>('/offers');
export const getOffer = (id: number) => api.get<Offer>(`/offers/${id}`);
export const getActiveOffers = () => api.get<Offer[]>('/offers/active');
export const createOffer = (data: {
  title: string;
  description?: string;
  originLocationId?: number;
  destinationLocationId?: number;
  transportationType?: string;
  discountPercentage: number;
  validFrom: string;
  validTo: string;
}) => api.post<Offer>('/offers', data);
export const updateOffer = (id: number, data: {
  title: string;
  description?: string;
  originLocationId?: number;
  destinationLocationId?: number;
  transportationType?: string;
  discountPercentage: number;
  validFrom: string;
  validTo: string;
}) => api.put<Offer>(`/offers/${id}`, data);
export const toggleOffer = (id: number) => api.patch<Offer>(`/offers/${id}/toggle`);
export const deleteOffer = (id: number) => api.delete(`/offers/${id}`);
