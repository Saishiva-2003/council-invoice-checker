import { BrowserRouter, Link, Route, Routes } from 'react-router-dom';
import { AppHeader } from './components/AppHeader';
import { ClerkProvider } from './lib/clerk';
import { InboxPage } from './pages/InboxPage';
import { InvoicePage } from './pages/InvoicePage';

function NotFound() {
  return (
    <main className="page-message">
      <p>This page does not exist.</p>
      <Link to="/">Go to all invoices</Link>
    </main>
  );
}

export default function App() {
  return (
    <ClerkProvider>
      <BrowserRouter>
        <AppHeader />
        <Routes>
          <Route path="/" element={<InboxPage />} />
          <Route path="/invoices/:id" element={<InvoicePage />} />
          <Route path="*" element={<NotFound />} />
        </Routes>
      </BrowserRouter>
    </ClerkProvider>
  );
}
