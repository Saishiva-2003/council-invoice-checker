import { Link } from 'react-router-dom';
import { useClerk } from '../lib/clerk';

export function AppHeader() {
  const { name, setName } = useClerk();

  return (
    <header className="app-header">
      <Link to="/" className="brand">
        <span className="brand__council">Riverton City Council</span>
        <span className="brand__product">Invoice checker</span>
      </Link>
      <label className="clerk-name">
        <span className="clerk-name__label">Your name</span>
        <input
          type="text"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder="Recorded on every action"
          autoComplete="name"
          maxLength={100}
        />
      </label>
    </header>
  );
}
