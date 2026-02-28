import React, { useEffect, useState } from 'react';
import { Table, Button, Modal, Form, Input, InputNumber, Select, DatePicker, Space, Popconfirm, Switch, Tag, message, Card, Typography } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import type { Offer, Location } from '../types';
import { getOffers, createOffer, updateOffer, toggleOffer, deleteOffer, getLocations } from '../api';

const TRANSPORT_COLORS: Record<string, string> = { FLIGHT: 'blue', BUS: 'green', SUBWAY: 'orange', UBER: 'purple' };

const OffersPage: React.FC = () => {
  const [data, setData] = useState<Offer[]>([]);
  const [locations, setLocations] = useState<Location[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Offer | null>(null);
  const [form] = Form.useForm();

  const fetchData = async () => {
    setLoading(true);
    try {
      const [oRes, lRes] = await Promise.all([getOffers(), getLocations()]);
      setData(oRes.data);
      setLocations(lRes.data);
    } catch {
      message.error('Failed to load data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchData(); }, []);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    setModalOpen(true);
  };

  const openEdit = (record: Offer) => {
    setEditing(record);
    form.setFieldsValue({
      title: record.title,
      description: record.description,
      originLocationId: record.originLocation?.id ?? undefined,
      destinationLocationId: record.destinationLocation?.id ?? undefined,
      transportationType: record.transportationType ?? undefined,
      discountPercentage: record.discountPercentage,
      dateRange: [dayjs(record.validFrom), dayjs(record.validTo)],
    });
    setModalOpen(true);
  };

  const handleSubmit = async () => {
    const values = await form.validateFields();
    const payload = {
      title: values.title,
      description: values.description || undefined,
      originLocationId: values.originLocationId || undefined,
      destinationLocationId: values.destinationLocationId || undefined,
      transportationType: values.transportationType || undefined,
      discountPercentage: values.discountPercentage,
      validFrom: values.dateRange[0].format('YYYY-MM-DD'),
      validTo: values.dateRange[1].format('YYYY-MM-DD'),
    };
    try {
      if (editing) {
        await updateOffer(editing.id, payload);
        message.success('Offer updated');
      } else {
        await createOffer(payload);
        message.success('Offer created');
      }
      setModalOpen(false);
      fetchData();
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Operation failed');
    }
  };

  const handleToggle = async (id: number) => {
    try {
      await toggleOffer(id);
      fetchData();
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Toggle failed');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteOffer(id);
      message.success('Offer deleted');
      fetchData();
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Delete failed');
    }
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: 'Title', dataIndex: 'title', key: 'title' },
    {
      title: 'Origin',
      key: 'origin',
      render: (_: any, r: Offer) =>
        r.originLocation ? `${r.originLocation.name} (${r.originLocation.locationCode})` : <Tag>All</Tag>,
    },
    {
      title: 'Destination',
      key: 'dest',
      render: (_: any, r: Offer) =>
        r.destinationLocation ? `${r.destinationLocation.name} (${r.destinationLocation.locationCode})` : <Tag>All</Tag>,
    },
    {
      title: 'Type',
      key: 'type',
      width: 100,
      render: (_: any, r: Offer) =>
        r.transportationType ? <Tag color={TRANSPORT_COLORS[r.transportationType]}>{r.transportationType}</Tag> : <Tag>All</Tag>,
    },
    {
      title: 'Discount',
      dataIndex: 'discountPercentage',
      key: 'discount',
      width: 100,
      render: (v: number) => <Typography.Text strong style={{ color: '#f5222d' }}>%{v}</Typography.Text>,
    },
    {
      title: 'Period',
      key: 'period',
      render: (_: any, r: Offer) => `${r.validFrom} ~ ${r.validTo}`,
    },
    {
      title: 'Active',
      key: 'active',
      width: 80,
      render: (_: any, r: Offer) => (
        <Switch checked={r.active} onChange={() => handleToggle(r.id)} size="small" />
      ),
    },
    {
      title: 'Actions',
      key: 'actions',
      width: 120,
      render: (_: any, record: Offer) => (
        <Space>
          <Button icon={<EditOutlined />} size="small" onClick={() => openEdit(record)} />
          <Popconfirm title="Delete this offer?" onConfirm={() => handleDelete(record.id)}>
            <Button icon={<DeleteOutlined />} size="small" danger />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const locationOptions = [
    { label: 'All (Global)', value: '' },
    ...locations.map((l) => ({ label: `${l.name} (${l.locationCode})`, value: l.id })),
  ];

  return (
    <Card title="Offers & Campaigns" extra={<Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>Add Offer</Button>}>
      <Table dataSource={data} columns={columns} rowKey="id" loading={loading} pagination={false} />
      <Modal
        title={editing ? 'Edit Offer' : 'New Offer'}
        open={modalOpen}
        onOk={handleSubmit}
        onCancel={() => setModalOpen(false)}
        okText={editing ? 'Update' : 'Create'}
        width={600}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="title" label="Title" rules={[{ required: true, message: 'Title is required' }]}>
            <Input placeholder="e.g. Early Bird Flight Deal" />
          </Form.Item>
          <Form.Item name="description" label="Description">
            <Input.TextArea rows={2} placeholder="Optional description" />
          </Form.Item>
          <Form.Item name="originLocationId" label="Origin (leave empty for all origins)">
            <Select options={locationOptions} showSearch optionFilterProp="label" placeholder="All origins" allowClear />
          </Form.Item>
          <Form.Item name="destinationLocationId" label="Destination (leave empty for all destinations)">
            <Select options={locationOptions} showSearch optionFilterProp="label" placeholder="All destinations" allowClear />
          </Form.Item>
          <Form.Item name="transportationType" label="Transportation Type (leave empty for all types)">
            <Select
              options={[
                { label: 'All Types', value: '' },
                ...['FLIGHT', 'BUS', 'SUBWAY', 'UBER'].map((t) => ({ label: t, value: t })),
              ]}
              placeholder="All types"
              allowClear
            />
          </Form.Item>
          <Form.Item name="discountPercentage" label="Discount %" rules={[{ required: true, message: 'Discount is required' }]}>
            <InputNumber min={0.01} max={100} step={0.5} style={{ width: '100%' }} placeholder="e.g. 20" />
          </Form.Item>
          <Form.Item name="dateRange" label="Valid Period" rules={[{ required: true, message: 'Date range is required' }]}>
            <DatePicker.RangePicker style={{ width: '100%' }} />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
};

export default OffersPage;
