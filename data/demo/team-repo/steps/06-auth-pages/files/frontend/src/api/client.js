import axios from 'axios';

// 모든 API 호출이 쓰는 axios 인스턴스. 개발 서버가 /api를 백엔드(8080)로 넘긴다.
const client = axios.create({ baseURL: '/api', timeout: 10000 });

// 로그인 때 저장한 Access 토큰을 요청마다 붙인다
client.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export default client;
