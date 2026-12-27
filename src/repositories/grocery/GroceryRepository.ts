import { writeBatch, type QueryConstraint } from 'firebase/firestore';
import { COLLECTIONS, firestoreDb } from '../../config/firebase';
import FirestoreDataProvider from '../../services/Data/FirestoreDataProvider';
import type { GroceryItem, Withdrawal } from '../../type/AppType';
import {
  groceryItemDataMapper,
  withdrawalDataMapper,
} from '../../utils/dataMappers';
import { withWriteTimeout } from '../../utils/networking';
import type BaseRepository from '../BaseRepository';

export default class GroceryRepository
  implements BaseRepository<GroceryItem, QueryConstraint>
{
  // Concrete providers rather than the DataProvider contract: checkout()
  // needs both collections in the same Firestore batch.
  private readonly dataProvider: FirestoreDataProvider<GroceryItem>;
  private readonly withdrawalProvider: FirestoreDataProvider<Withdrawal>;

  constructor() {
    this.dataProvider = new FirestoreDataProvider<GroceryItem>(
      COLLECTIONS.groceryItems,
      groceryItemDataMapper
    );
    this.withdrawalProvider = new FirestoreDataProvider<Withdrawal>(
      COLLECTIONS.withdrawals,
      withdrawalDataMapper
    );
  }

  async getAll(constraints?: QueryConstraint[]): Promise<GroceryItem[]> {
    return await this.dataProvider.getAll(constraints);
  }

  subscribe(
    constraints: QueryConstraint[],
    onData: (items: GroceryItem[]) => void,
    onError: (error: unknown) => void
  ): () => void {
    return this.dataProvider.subscribe(constraints, onData, onError);
  }

  async createOne(data: GroceryItem): Promise<void> {
    await this.dataProvider.createOne(data);
  }

  async getByUnique(unique: string | number): Promise<GroceryItem> {
    return await this.dataProvider.getByUnique(String(unique));
  }

  async deleteByUnique(unique: string | number): Promise<void> {
    await this.dataProvider.deleteByUnique(String(unique));
  }

  async updateOne(data: GroceryItem): Promise<void> {
    const { id: idToUpdate, ...rest } = data;
    await this.dataProvider.updateOne(idToUpdate!, rest);
  }

  /**
   * Creates the withdrawal and removes the bought items in one atomic write,
   * so a failure can't leave both or neither.
   */
  async checkout(
    withdrawal: Withdrawal,
    boughtItems: GroceryItem[]
  ): Promise<void> {
    const batch = writeBatch(firestoreDb);
    this.withdrawalProvider.addToBatch(batch, { creates: [withdrawal] });
    this.dataProvider.addToBatch(batch, {
      deletes: boughtItems.map(({ id }) => id!),
    });
    await withWriteTimeout(batch.commit(), 8000);
  }
}
