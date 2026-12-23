import { Outlet } from "react-router-dom";
import "./AdminLayout.scss";
export default function AdminLayout() {
  return (
    <main>
      <Outlet />
    </main>
  );
}
