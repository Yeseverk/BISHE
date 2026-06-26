import { findProject, type ProjectItem } from './catalog';

const CART_KEY = 'hangkai_intent_cart';

export interface CartItem {
  projectId: string;
  quantity: number;
}

export function readCart(): CartItem[] {
  try {
    const raw = localStorage.getItem(CART_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function writeCart(items: CartItem[]) {
  localStorage.setItem(CART_KEY, JSON.stringify(items));
  window.dispatchEvent(new Event('cart-updated'));
}

export function addToCart(projectId: string) {
  const items = readCart();
  const current = items.find((item) => item.projectId === projectId);
  if (current) {
    current.quantity += 1;
  } else {
    items.push({ projectId, quantity: 1 });
  }
  writeCart(items);
}

export function removeFromCart(projectId: string) {
  writeCart(readCart().filter((item) => item.projectId !== projectId));
}

export function updateCartQuantity(projectId: string, quantity: number) {
  const next = readCart().map((item) =>
    item.projectId === projectId ? { ...item, quantity: Math.max(1, quantity) } : item,
  );
  writeCart(next);
}

export function clearCart() {
  writeCart([]);
}

export function cartCount() {
  return readCart().reduce((sum, item) => sum + item.quantity, 0);
}

export function cartProjects(): Array<{ item: CartItem; project: ProjectItem }> {
  return readCart()
    .map((item) => ({ item, project: findProject(item.projectId) }))
    .filter((entry): entry is { item: CartItem; project: ProjectItem } => Boolean(entry.project));
}
