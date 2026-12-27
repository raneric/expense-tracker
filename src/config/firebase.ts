// Import the functions you need from the SDKs you need
import { initializeApp, type FirebaseApp } from 'firebase/app';
import {
  Firestore,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from 'firebase/firestore';
import {
  getAuth,
  browserLocalPersistence,
  setPersistence,
  type Auth,
} from 'firebase/auth';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_API_KEY,
  authDomain: import.meta.env.VITE_AUTH_DOMAIN,
  databaseURL: import.meta.env.VITE_DATABASE_URL,
  projectId: import.meta.env.VITE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_APP_ID,
  measurementId: import.meta.env.VITE_MEASUREMENT_ID,
};

class FirebaseService {
  private static instance: FirebaseService;
  public app: FirebaseApp;
  public auth: Auth;
  public db: Firestore;

  private constructor() {
    this.app = initializeApp(firebaseConfig);
    this.auth = getAuth(this.app);
    // Keep a copy of the user's data in IndexedDB: repeat visits read from
    // the cache, the app keeps working on a weak connection, and saves made
    // offline are queued and synced later. The multi-tab manager lets several
    // open tabs share the cache. If IndexedDB is unavailable (some private
    // browsing modes), Firestore falls back to an in-memory cache.
    this.db = initializeFirestore(this.app, {
      localCache: persistentLocalCache({
        tabManager: persistentMultipleTabManager(),
      }),
    });
  }

  public static async getInstance(): Promise<FirebaseService> {
    if (!FirebaseService.instance) {
      const svc = new FirebaseService();
      await setPersistence(svc.auth, browserLocalPersistence);

      FirebaseService.instance = svc;
    }
    return FirebaseService.instance;
  }
}

export const firebaseService = await FirebaseService.getInstance();
export const { auth: firebaseAuth, db: firestoreDb } = firebaseService;
export const COLLECTIONS = {
  withdrawals: import.meta.env.DEV ? 'withdrawals_dev' : 'withdrawals',
  saving: import.meta.env.DEV ? 'saving_dev' : 'saving',
  gasEvents: import.meta.env.DEV ? 'gas_events_dev' : 'gas_events',
  groceryItems: import.meta.env.DEV ? 'grocery_items_dev' : 'grocery_items',
  userInfo: import.meta.env.DEV ? 'users_dev' : 'users',
} as const;
