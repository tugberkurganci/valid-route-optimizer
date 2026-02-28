export interface Location {
  id: number;
  name: string;
  country: string;
  city: string;
  locationCode: string;
  latitude?: number;
  longitude?: number;
}

export interface Transportation {
  id: number;
  originLocation: Location;
  destinationLocation: Location;
  transportationType: TransportationType;
  operatingDays: number[];
}

export type TransportationType = 'FLIGHT' | 'BUS' | 'SUBWAY' | 'UBER';

export interface RouteLeg {
  originLocationCode: string;
  originLocationName: string;
  originLatitude?: number;
  originLongitude?: number;
  destinationLocationCode: string;
  destinationLocationName: string;
  destinationLatitude?: number;
  destinationLongitude?: number;
  transportationType: TransportationType;
}

export interface Route {
  origin: string;
  destination: string;
  legs: RouteLeg[];
}

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
}

export interface ErrorResponse {
  status: number;
  error: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
