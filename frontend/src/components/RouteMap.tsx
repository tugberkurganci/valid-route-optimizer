import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import type { Route, TransportationType } from '../types';

const LINE_COLORS: Record<TransportationType, string> = {
  FLIGHT: '#1677ff',
  BUS: '#52c41a',
  SUBWAY: '#fa8c16',
  UBER: '#722ed1',
};

const DASH_PATTERNS: Record<TransportationType, string> = {
  FLIGHT: '',
  BUS: '10, 6',
  SUBWAY: '4, 8',
  UBER: '2, 6',
};

interface Props {
  route: Route;
}

const RouteMap: React.FC<Props> = ({ route }) => {
  const mapRef = useRef<HTMLDivElement>(null);
  const mapInstance = useRef<L.Map | null>(null);

  useEffect(() => {
    if (!mapRef.current) return;

    // Collect all points
    const points: { lat: number; lng: number; name: string; code: string }[] = [];
    route.legs.forEach((leg, i) => {
      if (i === 0 && leg.originLatitude && leg.originLongitude) {
        points.push({ lat: leg.originLatitude, lng: leg.originLongitude, name: leg.originLocationName, code: leg.originLocationCode });
      }
      if (leg.destinationLatitude && leg.destinationLongitude) {
        points.push({ lat: leg.destinationLatitude, lng: leg.destinationLongitude, name: leg.destinationLocationName, code: leg.destinationLocationCode });
      }
    });

    if (points.length < 2) return;

    // Clean up previous map
    if (mapInstance.current) {
      mapInstance.current.remove();
      mapInstance.current = null;
    }

    const map = L.map(mapRef.current);
    mapInstance.current = map;

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
    }).addTo(map);

    // Add markers
    const markerIcon = L.icon({
      iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
      iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
      shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
      iconSize: [25, 41],
      iconAnchor: [12, 41],
      popupAnchor: [1, -34],
    });

    points.forEach((pt) => {
      L.marker([pt.lat, pt.lng], { icon: markerIcon })
        .addTo(map)
        .bindPopup(`<b>${pt.name}</b><br/>${pt.code}`);
    });

    // Draw lines for each leg
    route.legs.forEach((leg) => {
      if (leg.originLatitude && leg.originLongitude && leg.destinationLatitude && leg.destinationLongitude) {
        L.polyline(
          [[leg.originLatitude, leg.originLongitude], [leg.destinationLatitude, leg.destinationLongitude]],
          { color: LINE_COLORS[leg.transportationType], weight: 3, dashArray: DASH_PATTERNS[leg.transportationType] || undefined }
        ).addTo(map);
      }
    });

    // Fit bounds
    const bounds = L.latLngBounds(points.map((p) => [p.lat, p.lng] as [number, number]));
    map.fitBounds(bounds, { padding: [40, 40] });

    return () => {
      if (mapInstance.current) {
        mapInstance.current.remove();
        mapInstance.current = null;
      }
    };
  }, [route]);

  return <div ref={mapRef} style={{ height: 300, width: '100%', borderRadius: 8, marginBottom: 16 }} />;
};

export default RouteMap;
