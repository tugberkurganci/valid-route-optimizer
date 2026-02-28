import React, { useEffect, useState } from 'react';
import { Card, Select, DatePicker, Button, Table, Drawer, Tag, Typography, Space, message, Empty, Steps } from 'antd';
import { SearchOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import type { Location, Route, RouteLeg } from '../types';
import { getLocations, searchRoutes } from '../api';
import RouteMap from '../components/RouteMap';

const TRANSPORT_COLORS: Record<string, string> = { FLIGHT: 'blue', BUS: 'green', SUBWAY: 'orange', UBER: 'purple' };
const TRANSPORT_ICONS: Record<string, string> = { FLIGHT: '✈', BUS: '🚌', SUBWAY: '🚇', UBER: '🚗' };

const RoutesPage: React.FC = () => {
  const [locations, setLocations] = useState<Location[]>([]);
  const [origin, setOrigin] = useState<string>();
  const [destination, setDestination] = useState<string>();
  const [date, setDate] = useState<dayjs.Dayjs | null>(dayjs());
  const [routes, setRoutes] = useState<Route[]>([]);
  const [loading, setLoading] = useState(false);
  const [searched, setSearched] = useState(false);
  const [selectedRoute, setSelectedRoute] = useState<Route | null>(null);

  useEffect(() => {
    getLocations().then((res) => setLocations(res.data)).catch(() => {});
  }, []);

  const handleSearch = async () => {
    if (!origin || !destination || !date) {
      message.warning('Please fill in all fields');
      return;
    }
    setLoading(true);
    setSearched(true);
    try {
      const res = await searchRoutes(origin, destination, date.format('YYYY-MM-DD'));
      setRoutes(res.data);
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Search failed');
      setRoutes([]);
    } finally {
      setLoading(false);
    }
  };

  const buildRouteSummary = (route: Route) =>
    route.legs.map((l) => `${l.originLocationCode} →[${l.transportationType}]→ ${l.destinationLocationCode}`).join(' ');

  const locationOptions = locations.map((l) => ({
    label: `${l.name} (${l.locationCode})`,
    value: l.locationCode,
  }));

  const columns = [
    { title: '#', key: 'index', width: 50, render: (_: any, __: any, i: number) => i + 1 },
    {
      title: 'Legs',
      key: 'legs',
      render: (_: any, r: Route) => (
        <Space wrap>
          {r.legs.map((leg, i) => (
            <React.Fragment key={i}>
              {i > 0 && <span>→</span>}
              <Tag color={TRANSPORT_COLORS[leg.transportationType]}>
                {TRANSPORT_ICONS[leg.transportationType]} {leg.transportationType}
              </Tag>
            </React.Fragment>
          ))}
        </Space>
      ),
    },
    {
      title: 'Route',
      key: 'route',
      render: (_: any, r: Route) => (
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          {buildRouteSummary(r)}
        </Typography.Text>
      ),
    },
    {
      title: '',
      key: 'action',
      width: 80,
      render: (_: any, r: Route) => (
        <Button size="small" onClick={() => setSelectedRoute(r)}>
          Details
        </Button>
      ),
    },
  ];

  const buildTimelineSteps = (legs: RouteLeg[]) => {
    const steps: { title: string; description: string }[] = [];
    legs.forEach((leg, i) => {
      if (i === 0) {
        steps.push({ title: `${leg.originLocationName} (${leg.originLocationCode})`, description: 'Start' });
      }
      steps.push({
        title: `${TRANSPORT_ICONS[leg.transportationType]} ${leg.transportationType}`,
        description: `${leg.originLocationCode} → ${leg.destinationLocationCode}`,
      });
      steps.push({
        title: `${leg.destinationLocationName} (${leg.destinationLocationCode})`,
        description: i === legs.length - 1 ? 'End' : 'Transfer',
      });
    });
    return steps;
  };

  return (
    <>
      <Card title="Route Search">
        <Space wrap size="middle" style={{ marginBottom: 16, width: '100%' }}>
          <Select
            showSearch
            style={{ width: 280 }}
            placeholder="Origin"
            options={locationOptions}
            optionFilterProp="label"
            value={origin}
            onChange={setOrigin}
          />
          <Select
            showSearch
            style={{ width: 280 }}
            placeholder="Destination"
            options={locationOptions}
            optionFilterProp="label"
            value={destination}
            onChange={setDestination}
          />
          <DatePicker value={date} onChange={setDate} style={{ width: 160 }} />
          <Button type="primary" icon={<SearchOutlined />} onClick={handleSearch} loading={loading}>
            Search
          </Button>
        </Space>

        {searched && (
          routes.length > 0 ? (
            <>
              <Typography.Text strong>{routes.length} route(s) found</Typography.Text>
              <Table
                dataSource={routes}
                columns={columns}
                rowKey={(_, i) => String(i)}
                pagination={false}
                style={{ marginTop: 12 }}
                size="middle"
              />
            </>
          ) : (
            <Empty description="No routes found for the selected criteria" />
          )
        )}
      </Card>

      <Drawer
        title="Route Details"
        open={!!selectedRoute}
        onClose={() => setSelectedRoute(null)}
        width={400}
      >
        {selectedRoute && (
          <>
            <RouteMap route={selectedRoute} />
            <Steps
              direction="vertical"
              current={buildTimelineSteps(selectedRoute.legs).length}
              items={buildTimelineSteps(selectedRoute.legs)}
            />
          </>
        )}
      </Drawer>
    </>
  );
};

export default RoutesPage;
