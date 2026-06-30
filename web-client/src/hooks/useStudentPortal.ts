import { useCallback, useEffect, useState } from 'react';
import { ApiError } from '../lib/api';
import { trackEvent } from '../lib/analytics';
import {
  clearStudentSession,
  fetchPortal,
  getStudentToken,
  loginStudent,
  sendVerificationCode,
  type PortalData,
} from '../lib/services';

function notifySessionChanged() {
  window.dispatchEvent(new Event('storage'));
}

export function useStudentPortal() {
  const [contact, setContact] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [code, setCode] = useState('');
  const [portal, setPortal] = useState<PortalData | null>(null);
  const [loading, setLoading] = useState(false);
  const [codeCooldown, setCodeCooldown] = useState(0);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const refreshPortal = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchPortal();
      setPortal(data);
    } catch (err) {
      clearStudentSession();
      setPortal(null);
      setError(err instanceof Error ? err.message : '登录状态已失效，请重新登录');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (!getStudentToken()) return;
    void refreshPortal();
  }, [refreshPortal]);

  useEffect(() => {
    if (codeCooldown <= 0) return;
    const timer = window.setTimeout(() => setCodeCooldown((value) => Math.max(0, value - 1)), 1000);
    return () => window.clearTimeout(timer);
  }, [codeCooldown]);

  async function sendCode() {
    if (!contact.trim()) {
      setError('请填写手机号或邮箱');
      return;
    }
    if (codeCooldown > 0) {
      return;
    }
    setLoading(true);
    setError('');
    setMessage('');
    try {
      await sendVerificationCode(contact.trim());
      setMessage('验证码已发送，请查看短信、邮箱或开发环境日志');
      setCodeCooldown(60);
    } catch (err) {
      setError(err instanceof Error ? err.message : '验证码发送失败');
    } finally {
      setLoading(false);
    }
  }

  async function login() {
    if (!contact.trim() || !code.trim()) {
      setError('请填写联系方式和验证码');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const data = await loginStudent({
        contact: contact.trim(),
        displayName: displayName.trim() || '学生用户',
        verificationCode: code.trim(),
      });
      setPortal(data);
      trackEvent({ eventType: 'ACCOUNT_LOGIN', target: 'student_account', detail: data.account.id });
      setMessage('登录成功');
      notifySessionChanged();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : '登录失败，请检查验证码');
    } finally {
      setLoading(false);
    }
  }

  function logout() {
    clearStudentSession();
    setPortal(null);
    setMessage('');
    setError('');
    notifySessionChanged();
  }

  return {
    contact,
    displayName,
    code,
    portal,
    loading,
    codeCooldown,
    message,
    error,
    setContact,
    setDisplayName,
    setCode,
    refreshPortal,
    sendCode,
    login,
    logout,
  };
}
