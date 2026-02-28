import React, { useEffect, useState } from 'react';
import { Table, Button, Modal, Form, Input, InputNumber, Select, Space, Popconfirm, message, Card, Tag, Checkbox } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import type { Transportation, Location } from '../types';
import { getTransportations, createTransportation, updateTransportation, deleteTransportation, getLocations } from '../api';

const DAY_LABELS: Record<number, string> = { 1: 'Mon', 2: 'Tue', 3: 'Wed', 4: 'Thu', 5: 'Fri', 6: 'Sat', 7: 'Sun' };
const TRANSPORT_COLORS: Record<string, string> = { FLIGHT: 'blue', BUS: 'green', SUBWAY: 'orange', UBER: 'purple' };

const TransportationsPage: React.FC = () => {
  const [data, setData] = useState<Transportation[]>([]);
  const [locations, setLocations] = useState<Location[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Transportation | null>(null);
  const [form] = Form.useForm();

  const fetchData = async () => {
    setLoading(true);
    try {
      const [tRes, lRes] = await Promise.all([getTransportations(), getLocations()]);
      setData(tRes.data);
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

  const openEdit = (record: Transportation) => {
    setEditing(record);
    form.setFieldsValue({
      originLocationId: record.originLocation.id,
      destinationLocationId: record.destinationLocation.id,
      transportationType: record.transportationType,
      operatingDays: record.operatingDays,
      company: record.company,
      price: record.price,
    });
    setModalOpen(true);
  };

  const handleSubmit = async () => {
    const values = await form.validateFields();
    try {
      if (editing) {
        await updateTransportation(editing.id, values);
        message.success('Transportation updated');
      } else {
        await createTransportation(values);
        message.success('Transportation created');
      }
      setModalOpen(false);
      fetchData();
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Operation failed');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteTransportation(id);
      message.success('Transportation deleted');
      fetchData();
    } catch (err: any) {
      message.error(err.response?.data?.message || 'Delete failed');
    }
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    {
      title: 'Origin',
      key: 'origin',
      render: (_: any, r: Transportation) => `${r.originLocation.name} (${r.originLocation.locationCode})`,
    },
    {
      title: 'Destination',
      key: 'dest',
      render: (_: any, r: Transportation) => `${r.destinationLocation.name} (${r.destinationLocation.locationCode})`,
    },
    {
      title: 'Type',
      dataIndex: 'transportationType',
      key: 'type',
      width: 100,
      render: (type: string) => <Tag color={TRANSPORT_COLORS[type]}>{type}</Tag>,
    },
    {
      title: 'Company',
      dataIndex: 'company',
      key: 'company',
      render: (v: string) => v || '-',
    },
    {
      title: 'Price',
      dataIndex: 'price',
      key: 'price',
      width: 100,
      render: (v: number) => v != null ? `$${v.toFixed(2)}` : '-',
    },
    {
      title: 'Operating Days',
      dataIndex: 'operatingDays',
      key: 'days',
      render: (days: number[]) => days.map((d) => DAY_LABELS[d]).join(', '),
    },
    {
      title: 'Actions',
      key: 'actions',
      width: 120,
      render: (_: any, record: Transportation) => (
        <Space>
          <Button icon={<EditOutlined />} size="small" onClick={() => openEdit(record)} />
          <Popconfirm title="Delete?" onConfirm={() => handleDelete(record.id)}>
            <Button icon={<DeleteOutlined />} size="small" danger />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const locationOptions = locations.map((l) => ({ label: `${l.name} (${l.locationCode})`, value: l.id }));

  return (
    <Card title="Transportations" extra={<Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>Add Transportation</Button>}>
      <Table dataSource={data} columns={columns} rowKey="id" loading={loading} pagination={false} />
      <Modal
        title={editing ? 'Edit Transportation' : 'New Transportation'}
        open={modalOpen}
        onOk={handleSubmit}
        onCancel={() => setModalOpen(false)}
        okText={editing ? 'Update' : 'Create'}
        width={520}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="originLocationId" label="Origin" rules={[{ required: true }]}>
            <Select options={locationOptions} showSearch optionFilterProp="label" placeholder="Select origin" />
          </Form.Item>
          <Form.Item name="destinationLocationId" label="Destination" rules={[{ required: true }]}>
            <Select options={locationOptions} showSearch optionFilterProp="label" placeholder="Select destination" />
          </Form.Item>
          <Form.Item name="transportationType" label="Type" rules={[{ required: true }]}>
            <Select options={['FLIGHT', 'BUS', 'SUBWAY', 'UBER'].map((t) => ({ label: t, value: t }))} />
          </Form.Item>
          <Form.Item name="company" label="Company">
            <Input placeholder="e.g. National Airlines" />
          </Form.Item>
          <Form.Item name="price" label="Price ($)">
            <InputNumber min={0} step={0.01} style={{ width: '100%' }} placeholder="e.g. 450.00" />
          </Form.Item>
          <Form.Item name="operatingDays" label="Operating Days" rules={[{ required: true }]}>
            <Checkbox.Group
              options={[1, 2, 3, 4, 5, 6, 7].map((d) => ({ label: DAY_LABELS[d], value: d }))}
            />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
};

export default TransportationsPage;
