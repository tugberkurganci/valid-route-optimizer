-- Locations
INSERT INTO locations (name, country, city, location_code) VALUES
('Istanbul Airport', 'Turkey', 'Istanbul', 'IST'),
('Sabiha Gokcen Airport', 'Turkey', 'Istanbul', 'SAW'),
('London Heathrow Airport', 'United Kingdom', 'London', 'LHR'),
('Antalya Airport', 'Turkey', 'Antalya', 'AYT'),
('Taksim Square', 'Turkey', 'Istanbul', 'CCIST'),
('Wembley Stadium', 'United Kingdom', 'London', 'WEMBL'),
('Kadikoy Ferry Terminal', 'Turkey', 'Istanbul', 'KDKOY'),
('Ankara Esenboga Airport', 'Turkey', 'Ankara', 'ESB'),
('Kizilay Square', 'Turkey', 'Ankara', 'KZLAY'),
('Gatwick Airport', 'United Kingdom', 'London', 'LGW');

-- Flights
INSERT INTO transportations (origin_location_id, destination_location_id, transportation_type, operating_days) VALUES
((SELECT id FROM locations WHERE location_code='IST'), (SELECT id FROM locations WHERE location_code='LHR'), 'FLIGHT', '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='SAW'), (SELECT id FROM locations WHERE location_code='LHR'), 'FLIGHT', '[1,3,5,7]'),
((SELECT id FROM locations WHERE location_code='IST'), (SELECT id FROM locations WHERE location_code='AYT'), 'FLIGHT', '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='ESB'), (SELECT id FROM locations WHERE location_code='LHR'), 'FLIGHT', '[2,4,6]'),
((SELECT id FROM locations WHERE location_code='IST'), (SELECT id FROM locations WHERE location_code='LGW'), 'FLIGHT', '[1,3,5]');

-- Pre-flight transfers (city → airport)
INSERT INTO transportations (origin_location_id, destination_location_id, transportation_type, operating_days) VALUES
((SELECT id FROM locations WHERE location_code='CCIST'), (SELECT id FROM locations WHERE location_code='IST'), 'UBER',   '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='CCIST'), (SELECT id FROM locations WHERE location_code='IST'), 'BUS',    '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='CCIST'), (SELECT id FROM locations WHERE location_code='IST'), 'SUBWAY', '[1,2,3,4,5]'),
((SELECT id FROM locations WHERE location_code='CCIST'), (SELECT id FROM locations WHERE location_code='SAW'), 'BUS',    '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='KDKOY'), (SELECT id FROM locations WHERE location_code='SAW'), 'BUS',    '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='KZLAY'), (SELECT id FROM locations WHERE location_code='ESB'), 'BUS',    '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='KZLAY'), (SELECT id FROM locations WHERE location_code='ESB'), 'SUBWAY', '[1,2,3,4,5]');

-- Post-flight transfers (airport → city)
INSERT INTO transportations (origin_location_id, destination_location_id, transportation_type, operating_days) VALUES
((SELECT id FROM locations WHERE location_code='LHR'), (SELECT id FROM locations WHERE location_code='WEMBL'), 'BUS',  '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='LHR'), (SELECT id FROM locations WHERE location_code='WEMBL'), 'UBER', '[1,2,3,4,5,6,7]'),
((SELECT id FROM locations WHERE location_code='LGW'), (SELECT id FROM locations WHERE location_code='WEMBL'), 'UBER', '[1,2,3,4,5,6,7]');

-- Users (admin/admin123, agency/agency123)
INSERT INTO users (username, password, role) VALUES
('admin',  '$2b$10$o45NITVy3jVw1KJ1Zlbaue7Cr8EuOEnJVcyF8ra9VkJFsIz9.GZki', 'ADMIN'),
('agency', '$2b$10$aN4kEKgvaWyXMcVlDEiOH.WueP1ZtwMpQkocWdWQzlYLNnY5PQRP.', 'AGENCY');
