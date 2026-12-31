#pragma once

#include <algorithm>
#include <atomic>
#include <cstddef>
#include <thread>
#include <unordered_map>

namespace rime::fork_t9 {

using ScorerReadyCallback = void (*)();

inline std::atomic<ScorerReadyCallback>& ScorerReadySlot() {
  static std::atomic<ScorerReadyCallback> slot{nullptr};
  return slot;
}

inline void SetScorerReadyCallback(ScorerReadyCallback cb) {
  ScorerReadySlot().store(cb, std::memory_order_release);
}

// Invoked strictly AFTER AsyncScorer releases its mutex to prevent lock-order inversion.
inline void NotifyScorerReady() {
  if (auto cb = ScorerReadySlot().load(std::memory_order_acquire)) {
    cb();
  }
}

// Adaptive thread count for ONNX Runtime fallback on multi-core Android devices (2..3 threads).
inline int ScorerThreads(bool kv) {
  if (!kv) return 1;
#if defined(__ANDROID__)
  const unsigned hw = std::thread::hardware_concurrency();
  if (hw >= 6) return 3;
#endif
  return 2;
}

// Half-eviction instead of full .clear() to avoid periodic cold-cache spikes during long typing sessions.
template <class Map>
inline void PruneScoreCache(Map& scores, size_t max_entries = 2048) {
  if (scores.size() < max_entries) return;
  const size_t target = max_entries / 2;
  auto it = scores.begin();
  while (scores.size() > target && it != scores.end()) {
    it = scores.erase(it);
  }
}

// Enable sentence-final particle EOS boost ONLY during post-pause refinement when the schema keeps it at 0,
// preserving mid-typing stability (avoiding 我把->我吧 while still improving 我们吗/礼貌吗 on pause).
constexpr double kPauseParticleEosWeight = 0.5;

inline double ParticleEosWeight(double configured, bool in_pause) {
  if (configured > 0.0) return configured;
  return in_pause ? kPauseParticleEosWeight : 0.0;
}

}  // namespace rime::fork_t9
