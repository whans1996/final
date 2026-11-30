import client from './client';

export const fetchStudies = (category) => client.get('/studies', { params: { category: category || undefined } });

export const fetchStudy = (id) => client.get(`/studies/${id}`);

export const createStudy = (body) => client.post('/studies', body);

export const joinStudy = (id) => client.post(`/studies/${id}/members`);
