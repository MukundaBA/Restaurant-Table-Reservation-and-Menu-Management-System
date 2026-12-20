import { MenuItem } from '../models/menu-item.model';

export interface MenuItemPhoto {
  src: string;
  alt: string;
}

const itemPhotos: Record<string, MenuItemPhoto> = {
  'chicken ghee roast': {
    src: '/images/menu/chicken-ghee-roast.jpg',
    alt: 'Chicken ghee roast',
  },
  'crispy okra': {
    src: '/images/menu/crispy-okra.jpg',
    alt: 'Crispy okra',
  },
  'dal makhani': {
    src: '/images/menu/dal-makhani.jpg',
    alt: 'Dal makhani',
  },
  'garlic naan': {
    src: '/images/menu/naan.jpg',
    alt: 'Naan',
  },
  'mango lassi': {
    src: '/images/menu/mango-lassi.jpg',
    alt: 'Mango lassi',
  },
  'paneer tikka': {
    src: '/images/menu/paneer-tikka.jpg',
    alt: 'Paneer tikka',
  },
  'mangalorean fish curry': {
    src: '/images/menu/fish-curry.jpg',
    alt: 'Mangalorean fish curry',
  },
  'hyderabadi chicken biryani': {
    src: '/images/menu/biryani.jpg',
    alt: 'Chicken biryani',
  },
  'gulab jamun': {
    src: '/images/menu/gulab-jamun.jpg',
    alt: 'Gulab jamun',
  },
};

const categoryPhotos: Record<string, string> = {
  'small plates': '/images/menu/paneer-tikka.jpg',
  'house curries': '/images/menu/fish-curry.jpg',
  'rice and breads': '/images/menu/biryani.jpg',
  desserts: '/images/menu/gulab-jamun.jpg',
};

export function resolveMenuItemPhoto(item: MenuItem): MenuItemPhoto | null {
  const itemName = item.itemName.trim().toLowerCase();
  const categoryName = item.category?.categoryName?.trim().toLowerCase() ?? '';
  const exactPhoto = itemPhotos[itemName];
  if (exactPhoto) {
    return exactPhoto;
  }

  const categoryPhoto = categoryPhotos[categoryName];
  return categoryPhoto ? { src: categoryPhoto, alt: '' } : null;
}
