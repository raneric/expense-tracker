import type { QueryConstraint } from 'firebase/firestore';
import { COLLECTIONS } from '../../config/firebase';
import type DataProvider from '../../services/Data/DataProvider';
import FirestoreDataProvider from '../../services/Data/FirestoreDataProvider';
import { type GasEvent } from '../../type/AppType';
import { gasEventsDataMapper } from '../../utils/dataMappers';
import type BaseRepository from '../BaseRepository';

export default class GasEventsRepository
  implements BaseRepository<GasEvent, QueryConstraint>
{
  private readonly dataProvider: DataProvider<GasEvent, QueryConstraint>;

  constructor() {
    this.dataProvider = new FirestoreDataProvider<GasEvent>(
      COLLECTIONS.gasEvents,
      gasEventsDataMapper
    );
  }

  async getAll(constraints?: QueryConstraint[]): Promise<GasEvent[]> {
    return await this.dataProvider.getAll(constraints);
  }

  async createOne(data: GasEvent): Promise<void> {
    await this.dataProvider.createOne(data);
  }

  async getByUnique(unique: string | number): Promise<GasEvent> {
    return await this.dataProvider.getByUnique(unique);
  }

  async deleteByUnique(unique: string | number): Promise<void> {
    await this.dataProvider.deleteByUnique(unique);
  }

  /**
   * Creates and updates gas events in one atomic write, so the
   * current/previous/done transition can never be left half-applied.
   */
  async commitTransition(
    creates: GasEvent[],
    updates: GasEvent[]
  ): Promise<void> {
    await this.dataProvider.commitBatch({
      creates,
      updates: updates.map(({ id, ...rest }) => ({ id: id!, data: rest })),
    });
  }

  async updateOne(data: GasEvent): Promise<void> {
    const { id: idToUpdate, ...rest } = data;
    await this.dataProvider.updateOne(idToUpdate!, rest);
  }
}
