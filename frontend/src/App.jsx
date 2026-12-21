import "./App.css";
import { Outlet, useMatch } from "react-router-dom";
import Header from "./features/header/Header";
import { CartProvider } from "./context/CartContext";

const App = () => {
  const home = useMatch("/");
  return (
    <>
      <CartProvider>
        {!home && <Header />}
        <main>
          <Outlet />
        </main>
      </CartProvider>
    </>
  );
};

export default App;
