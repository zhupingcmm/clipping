export interface EditingTemplate {
  id: number;
  userId?: number;
  name: string;
  description?: string;
  category?: string;
  config?: string;
  isSystem?: boolean;
  createdAt: string;
}
