export type DiningTableStatus = 'AVAILABLE' | 'MAINTENANCE';

export interface DiningTable {
  tableId?: number;
  tableNumber: number;
  seatingCapacity: number;
  sectionName: string;
  tableStatus: DiningTableStatus;
}
