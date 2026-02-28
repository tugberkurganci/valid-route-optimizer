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
  company?: string;
  price?: number;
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
  company?: string;
  price?: number;
  discountedPrice?: number;
  discountPercentage?: number;
  offerTitle?: string;
}

export interface Route {
  origin: string;
  destination: string;
  legs: RouteLeg[];
  totalPrice?: number;
  totalDiscountedPrice?: number;
  hasOffer?: boolean;
}

export interface Offer {
  id: number;
  title: string;
  description?: string;
  originLocation?: Location;
  destinationLocation?: Location;
  transportationType?: TransportationType;
  discountPercentage: number;
  validFrom: string;
  validTo: string;
  active: boolean;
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
