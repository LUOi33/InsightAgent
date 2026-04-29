import React from 'react';
import ReactDOM from 'react-dom/client';
import { ConfigProvider } from 'antd';
import App from './App';
import './styles.css';

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <ConfigProvider
      theme={{
        token: {
          colorPrimary: '#1f5eff',
          colorSuccess: '#16825d',
          colorWarning: '#b26b00',
          colorError: '#c7362f',
          borderRadius: 6,
          fontFamily: '"IBM Plex Sans", "Segoe UI", sans-serif'
        },
        components: {
          Layout: { bodyBg: '#f4f6f8', siderBg: '#111827' },
          Card: { borderRadiusLG: 6 },
          Button: { borderRadius: 6 }
        }
      }}
    >
      <App />
    </ConfigProvider>
  </React.StrictMode>
);

