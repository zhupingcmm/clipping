export interface BgmTrack {
  id: number;
  name: string;
  artist?: string;
  filePath: string;
  durationMs?: number;
  genre?: string;
  mood?: string;
  tempoBpm?: number;
  isRoyaltyFree?: boolean;
  tags?: string[];
}
