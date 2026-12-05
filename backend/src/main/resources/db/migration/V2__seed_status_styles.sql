-- Default status colours for both skins (RBT-12). Users can change them later (RBT-21).
INSERT INTO status_style (skin, status, fill, text_colour) VALUES
  ('LIGHT', 'STARTED',        '#FFD8A8', '#C2410C'),
  ('LIGHT', 'COMPLETED',      '#DCEFD8', '#5F875B'),
  ('LIGHT', 'COMPLETED_LATE', '#F4CFCF', '#9A4B4B'),
  ('LIGHT', 'OVERDUE',        '#E24B4A', '#FFFFFF'),
  ('LIGHT', 'POSTPONED',      '#E24B4A', '#FFFFFF'),
  ('LIGHT', 'FAILED',         '#8E1F1F', '#FFFFFF'),
  ('LIGHT', 'SKIPPED',        '#EEEEEE', '#6B6B6B'),
  ('DARK',  'STARTED',        '#5C3A16', '#FDBA74'),
  ('DARK',  'COMPLETED',      '#2F4A2C', '#A9D3A6'),
  ('DARK',  'COMPLETED_LATE', '#4F2A2A', '#F09595'),
  ('DARK',  'OVERDUE',        '#C0392B', '#FFFFFF'),
  ('DARK',  'POSTPONED',      '#C0392B', '#FFFFFF'),
  ('DARK',  'FAILED',         '#6E1414', '#FFFFFF'),
  ('DARK',  'SKIPPED',        '#2C2D30', '#A3A19B');
