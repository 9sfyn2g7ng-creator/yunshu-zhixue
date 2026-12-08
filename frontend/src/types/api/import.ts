export interface ImportErrorItem {
  field: string
  message: string
}

export interface ImportErrorRow {
  row_no: number
  errors: ImportErrorItem[]
  raw_data: Record<string, string> | null
}

export interface ImportBatch {
  id: string
  import_type: string
  status: string
  total_rows: number
  success_rows: number
  error_rows: number
  error_report_file_id: string | null
  error_report_url: string | null
  message: string
  started_at: string | null
  finished_at: string | null
}

export interface ImportResult {
  batch: ImportBatch
  errors: ImportErrorRow[]
}