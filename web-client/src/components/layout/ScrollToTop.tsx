import { useEffect } from 'react';
import { useLocation } from 'react-router-dom';

/** 路由切换时平滑回到顶部 */
export default function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, [pathname]);
  return null;
}
