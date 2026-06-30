export function makeIdempotencyKey(scope: string) {
  if (crypto.randomUUID) {
    return `${scope}-${crypto.randomUUID()}`;
  }
  return `${scope}-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}
