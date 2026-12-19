export type MenuItemAvailability = 'AVAILABLE' | 'UNAVAILABLE';

export interface MenuItem {
  itemId?: number;
  itemName: string;
  description?: string | null;
  category: { categoryId: number; categoryName?: string; description?: string | null; active?: boolean };
  price: number;
  dietaryLabel?: string | null;
  availabilityStatus: MenuItemAvailability;
}
