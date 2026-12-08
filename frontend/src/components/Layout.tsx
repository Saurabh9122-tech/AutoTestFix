import { NavLink, Outlet } from 'react-router-dom'
import { NAV_ITEMS } from '../nav'

export default function Layout() {
  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">AutoTestFix</div>
        <div className="tagline">Test, diagnose, repair, verify</div>
        <nav>
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.path === '/'}
              className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}