export enum VideoStatus {
  UPLOADED = 'UPLOADED',
  ANALYZING = 'ANALYZING',
  ANALYZED = 'ANALYZED',
  ERROR = 'ERROR',
}

export enum SegmentType {
  SCENE = 'SCENE',
  HIGHLIGHT = 'HIGHLIGHT',
  FILLER = 'FILLER',
  SILENCE = 'SILENCE',
}

export interface VideoUploadResponse {
  id: number;
  originalName: string;
  filePath: string;
  fileSize: number;
  durationMs: number;
  width: number;
  height: number;
  status: VideoStatus;
  hasTranscript: boolean;
}

export interface SegmentDTO {
  id: number;
  sourceVideoId: number;
  startMs: number;
  endMs: number;
  segmentType: SegmentType;
  score: number;
  label: string;
  transcript: string;
  selected: boolean;
  sortOrder: number;
}
