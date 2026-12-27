/**
 * Generic abstraction for data persistence operations.
 *
 * @template T Datasource entity type managed by the provider. (Raw type)
 * @template U The unique identifier type used to retrieve or delete an entity.
 * @template Q The query constraint type used to filter results.
 */
export default interface DataProvider<T, Q> {
  /**
   * Retrieves all entities matching the provided query constraints.
   *
   * @param queryConstraints Optional collection of query constraints used to filter the result set.
   * @returns A promise that resolves to an array of entities.
   */
  getAll(queryConstraints?: Q[]): Promise<T[]>;

  /**
   * Persists a new entity.
   *
   * @param data The entity to create.
   * @returns A promise that resolves when the entity has been created.
   */
  createOne(data: T): Promise<void>;

  /**
   * Retrieves a single entity using its unique identifier.
   *
   * @param unique The unique identifier of the entity.
   * @returns A promise that resolves to the matching entity.
   * @throws If no entity matching the identifier can be found.
   */
  getByUnique(unique: string | number): Promise<T>;

  /**
   * Deletes an entity using its unique identifier.
   *
   * @param unique The unique identifier of the entity to delete.
   * @returns A promise that resolves when the entity has been deleted.
   */
  deleteByUnique(unique: string | number): Promise<void>;

  /**
   * Updates an existing entity.
   *
   * @param id The identifier of the entity to update.
   * @param data The updated entity data.
   * @returns A promise that resolves when the update is complete.
   */
  updateOne(id: string, data: T): Promise<void>;

  /**
   * Listens to the entities matching the query constraints. `onData` runs
   * with the current result, then again after every change, including
   * changes made on this device that are not synced yet.
   *
   * @param queryConstraints Query constraints used to filter the result set.
   * @param onData Called with the full result set each time it changes.
   * @param onError Called when listening fails. No more data follows.
   * @returns A function that stops listening.
   */
  subscribe(
    queryConstraints: Q[],
    onData: (data: T[]) => void,
    onError: (error: unknown) => void
  ): () => void;

  /**
   * Applies several creates, updates and deletes in one atomic write: either
   * all of them are saved or none are.
   *
   * @param operations Entities to create, to update by id, and ids to delete.
   */
  commitBatch(operations: BatchOperations<T>): Promise<void>;
}

export interface BatchOperations<T> {
  creates?: T[];
  updates?: Array<{ id: string; data: T }>;
  deletes?: string[];
}
