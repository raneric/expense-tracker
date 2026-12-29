import { createBrowserRouter } from 'react-router-dom';
import Login from '../ui/features/login/Login';
import Main from '../ui/features/Main';
import Error from '../ui/features/shared/error/Error';
import {
  Dashboard,
  Gas,
  Grocery,
  Profile,
  WithdrawalHistory,
} from './lazyPages';
import { AppRoutes } from './routes';

const router = createBrowserRouter([
  {
    path: '/',
    element: <Main />,
    errorElement: <Error />,
    children: [
      {
        index: true,
        element: <Dashboard />,
      },
      {
        element: <Dashboard />,
        path: AppRoutes.DASHBOARD,
      },
      {
        element: <WithdrawalHistory />,
        path: AppRoutes.WITHDRAWS,
      },
      {
        element: <Grocery />,
        path: AppRoutes.GROCERY,
      },
      {
        element: <Profile />,
        path: AppRoutes.PROFILE,
      },
      {
        element: <Gas />,
        path: AppRoutes.GAS,
      },
    ],
  },
  {
    element: <Login />,
    path: AppRoutes.LOGIN,
  },
]);

export default router;
