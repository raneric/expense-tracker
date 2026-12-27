import { lazy } from 'react';

// Pages load on demand so the login screen doesn't download the charts,
// date pickers and every feature up front. Main shows a fallback while a
// page chunk loads.
export const Dashboard = lazy(
  () => import('../ui/features/dashboard/Dashboard')
);
export const Gas = lazy(() => import('../ui/features/gas/Gas'));
export const Grocery = lazy(() => import('../ui/features/grocery/Grocery'));
export const Profile = lazy(() => import('../ui/features/profile/Profile'));
export const WithdrawalHistory = lazy(
  () => import('../ui/features/withdraw/WithdrawalHistory')
);
