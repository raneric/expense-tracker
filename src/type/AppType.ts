import type { AppRoutes } from '../router/routes';
import type { REPOSITORY_LIST } from '../utils/Const';

type RoutePath = (typeof AppRoutes)[keyof typeof AppRoutes];

export type AppRoute = {
  path: RoutePath;
  name: string;
  displayName: string;
  icon?: React.ReactNode;
};

export interface WithdrawalDetail {
  reason: string;
  price: number;
}

export interface Withdrawal {
  id?: string;
  ownerId?: string;
  email?: string;
  reasons: string[];
  date: Date;
  amount: number;
  location: string;
  isForecast: boolean;
  comments?: string;
  details: WithdrawalDetail[];
}

export interface User {
  id: string;
  email: string;
}

export interface UserInfo extends User {
  firstName: string;
  lastName: string;
  pictureUrl: string;
  salary: number;
}

export interface LoginCredentials extends Omit<User, 'id'> {
  password: string;
}

export interface ValidatorConfig<T> {
  regex: RegExp;
  emptyMessage: string;
  invalidMessage: string;
  setError: React.Dispatch<React.SetStateAction<string>>;
  setValid: React.Dispatch<React.SetStateAction<boolean>>;
  setData: React.Dispatch<React.SetStateAction<T>>;
}

export type PrimitiveType = string | boolean | Date | number;

type GasEventType = 'done' | 'previous' | 'current';

export interface GasEvent {
  id?: string;
  ownerId: string;
  startDate: Date;
  endDate: Date | null;
  totalDays: number;
  type: GasEventType;
  price: number;
}

export type GasStatusInfo = {
  previous: GasEvent;
  current: GasEvent;
  forecast: string;
  inUseDays: number;
  isOverForecast: boolean;
  gaugeText: string;
};

export type RequestResult<T> =
  | { success: true; data: T }
  | { success: false; errorMessage: string };

export type DialogHookState =
  | { type: 'closed' }
  | { type: 'create' }
  | { type: 'filter' }
  | { type: 'edit'; withdrawal: Withdrawal }
  | { type: 'delete'; withdrawal: Withdrawal }
  | { type: 'forecast'; withdrawal: Withdrawal };

export type TablePaginationState = {
  page: number;
  rowsPerPage: number;
};

export interface DrawerState {
  isOpen: boolean;
  collapsed: boolean;
  variant?: 'permanent' | 'persistent' | 'temporary';
  width: number;
}

export type GasFormDialogData = {
  date: Date;
  price: number;
};

export interface Saving {
  id?: string;
  amount: number;
  month: Date;
  ownerId: string;
}

export interface GroceryItem {
  id?: string;
  ownerId: string;
  name: string;
  /** True once the item is in the cart, with its quantity and unit price. */
  isChecked: boolean;
  quantity: number;
  unitPrice: number;
  createdAt: Date;
}

export type GroceryPurchase = Pick<GroceryItem, 'quantity' | 'unitPrice'>;

export interface PeriodicAmount {
  label: string;
  amount: number;
}

export type MetricItemProps = {
  icon: React.ReactNode;
  label: string;
  value: string;
  color: string;
  trendingUp: boolean;
  rate?: string;
};

export interface FinancialOverview {
  currentWithdrawals: number;
  forecastedWithdrawals: number;
  forecastedSaving: number;
  previousMonthSaving: number;
  currentBalance: number;
  twoMonthsAgoSaving: number;
}

export interface DataMapper<T, U> {
  (input: T): U;
}

export type RepositoryType =
  (typeof REPOSITORY_LIST)[keyof typeof REPOSITORY_LIST];

export type ValidationResult = {
  success: boolean;
  message: string;
};
