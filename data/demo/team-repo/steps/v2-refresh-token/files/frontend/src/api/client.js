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

// 여러 요청이 동시에 401을 받아도 재발급은 한 번만 한다
let reissuing = null;

function reissue(refreshToken) {
  // client가 아니라 axios로 보내야 이 인터셉터를 다시 타지 않는다
  reissuing ??= axios
    .post('/api/auth/reissue', { refreshToken })
    .then(({ data }) => {
      localStorage.setItem('accessToken', data.accessToken);
      localStorage.setItem('refreshToken', data.refreshToken);
      return data.accessToken;
    })
    .finally(() => {
      reissuing = null;
    });
  return reissuing;
}

// Access 토큰이 만료돼 401이 오면 리프레시 토큰으로 재발급하고 원래 요청을 한 번 다시 보낸다
client.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config;
    const refreshToken = localStorage.getItem('refreshToken');
    if (error.response?.status !== 401 || !refreshToken || original._retried) {
      return Promise.reject(error);
    }
    original._retried = true;
    try {
      const accessToken = await reissue(refreshToken);
      original.headers.Authorization = `Bearer ${accessToken}`;
      return client(original);
    } catch (reissueError) {
      // 리프레시 토큰도 만료됐으면 로그인부터 다시
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('nickname');
      window.location.href = '/login';
      return Promise.reject(reissueError);
    }
  },
);

export default client;
