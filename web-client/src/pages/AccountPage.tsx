import Container from '../components/ui/Container';
import LoginPanel from '../components/account/LoginPanel';
import AuthenticatedPortal from '../components/account/AuthenticatedPortal';
import { useStudentPortal } from '../hooks/useStudentPortal';

export default function AccountPage() {
  const portal = useStudentPortal();

  return (
    <div className="py-10 sm:py-14">
      <Container>
        {portal.portal ? (
          <AuthenticatedPortal
            portal={portal.portal}
            loading={portal.loading}
            onRefresh={portal.refreshPortal}
            onLogout={portal.logout}
          />
        ) : (
          <LoginPanel
            contact={portal.contact}
            displayName={portal.displayName}
            code={portal.code}
            codeCooldown={portal.codeCooldown}
            loading={portal.loading}
            message={portal.message}
            error={portal.error}
            onContactChange={portal.setContact}
            onDisplayNameChange={portal.setDisplayName}
            onCodeChange={portal.setCode}
            onSendCode={portal.sendCode}
            onLogin={portal.login}
          />
        )}
      </Container>
    </div>
  );
}
