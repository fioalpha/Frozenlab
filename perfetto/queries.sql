-- Consultas para a aba Query (SQL) do Perfetto UI.

-- 1. Os maiores frames do app (Android 12+). Para só os frozen: AND a.dur > 700e6
SELECT a.ts, a.dur / 1e6 AS dur_ms, a.name AS vsync_id,
       a.jank_type, a.present_type, p.name AS processo
FROM actual_frame_timeline_slice a
JOIN process_track t ON a.track_id = t.id
JOIN process p USING (upid)
WHERE p.name = 'com.example.frozenlab'
ORDER BY a.dur DESC
LIMIT 20;

-- 2. Slices longos no main thread (acima de 50 ms).
SELECT s.ts, s.dur / 1e6 AS dur_ms, s.name, s.depth
FROM slice s
JOIN thread_track tt ON s.track_id = tt.id
JOIN thread USING (utid)
JOIN process USING (upid)
WHERE process.name = 'com.example.frozenlab'
  AND thread.is_main_thread = 1
  AND s.dur > 50e6
ORDER BY s.dur DESC
LIMIT 50;

-- 3. Onde cada caso do lab começa (slices Lab:*), em qualquer thread.
SELECT s.ts, s.dur / 1e6 AS dur_ms, s.name, thread.name AS thread
FROM slice s
JOIN thread_track tt ON s.track_id = tt.id
JOIN thread USING (utid)
JOIN process USING (upid)
WHERE process.name = 'com.example.frozenlab'
  AND s.name GLOB 'Lab:*'
ORDER BY s.ts;

-- 4. Para onde foi o tempo do main thread numa janela.
--    Troque <inicio> e <fim> pelo ts do frame (em ns).
SELECT ts.state, ts.io_wait, ts.blocked_function,
       SUM(ts.dur) / 1e6 AS total_ms
FROM thread_state ts
JOIN thread USING (utid)
JOIN process USING (upid)
WHERE process.name = 'com.example.frozenlab'
  AND thread.is_main_thread = 1
  AND ts.ts BETWEEN <inicio> AND <fim>
GROUP BY ts.state, ts.io_wait, ts.blocked_function
ORDER BY total_ms DESC;
