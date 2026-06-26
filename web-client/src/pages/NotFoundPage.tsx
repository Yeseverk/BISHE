import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import { Button } from '../components/ui/Button';

export default function NotFoundPage() {
  return (
    <Container>
      <div className="flex min-h-[60vh] flex-col items-center justify-center text-center">
        <div className="bg-gradient-to-r from-[var(--brand-primary)] to-[var(--accent-purple,#a78bfa)] bg-clip-text text-8xl font-bold text-transparent">
          404
        </div>
        <h1 className="mt-4 text-2xl font-semibold text-[var(--text-primary)]">页面走丢了</h1>
        <p className="mt-2 text-[var(--text-secondary)]">你访问的页面不存在或已被移动。</p>
        <Link to="/" className="mt-6">
          <Button size="lg">返回首页</Button>
        </Link>
      </div>
    </Container>
  );
}
