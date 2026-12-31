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

// Solution 2 (Sogou/WeChat-style T9 shorthand & habit recall):
// 1. Bypass dictionary_beam pruning for short (3..6 key) nine-key whole-input phrases so hot
//    trailing-initial words (e.g. 962 wo c -> 卧槽, 82623 ta ma d -> 他妈的) always enter the graph.
inline size_t WholeInputPhrasesBudget(size_t configured, bool nine_keys,
                                      bool normal_pass, size_t total) {
  if (configured > 0) return configured;
  if (nine_keys && normal_pass && total >= 3 && total <= 6) return 24;
  return 0;
}

// 2. Soften spelling_penalty for whole-input multi-char nine-key shorthand words:
//    - Trailing 1-key initial (unmatched <= 1.0, e.g. 962 wo c, 82623 ta ma d, 9267 wan s): 1.5 instead of 5.0
//    - Frequently committed (commit_count >= 2) multi-initial shorthand (e.g. 863 t m d): 1.8 per key
inline double EffectiveSpellingPenalty(double base_penalty, bool nine_keys,
                                       bool is_whole_input_word, size_t total,
                                       size_t code_size, double unmatched, int commit_count) {
  if (unmatched <= 1e-6) return 0.0;
  if (!nine_keys || !is_whole_input_word || total < 3 || code_size < 2) {
    return base_penalty * unmatched;
  }
  if (unmatched <= 1.0 + 1e-6) {
    return std::min(base_penalty, 1.5) * unmatched;
  }
  if (commit_count >= 2 && unmatched <= static_cast<double>(total) + 1e-6) {
    return std::min(base_penalty, 1.8) * unmatched;
  }
  return base_penalty * unmatched;
}

// 3. Allow user-learned multi-char nine-key shorthand words to participate in LearnedKeysScore:
//    - Full spelling (quality_len >= total): unchanged upstream behavior
//    - Trailing 1-key initial shorthand: eligible once committed >= 2 times
//    - Multi-key initial shorthand: eligible once committed >= 4 times
inline bool EligibleLearnedWholeEntry(bool nine_keys, size_t total, size_t chars,
                                      double quality_len, int commit_count) {
  if (chars < 1) return false;
  if (quality_len + 1e-9 >= static_cast<double>(total)) return true;
  if (!nine_keys || total < 3 || chars < 2) return false;
  const double unmatched = static_cast<double>(total) - quality_len;
  if (unmatched <= 1.0 + 1e-6 && commit_count >= 2) return true;
  return commit_count >= 4;
}

// 4. On 3..8 key nine-key inputs, allow a 2nd sentence slot when it is a single multi-char whole word
//    (still subject to far_behind margin) so hot/shorthand whole words surface at #2 even when #1 is full pinyin.
inline bool AllowSecondShortWholeWord(bool nine_keys, size_t total, size_t more_min_keys,
                                      size_t shown_sentences, size_t components_size, size_t chars) {
  return nine_keys && total >= 3 && total < more_min_keys && shown_sentences == 1 &&
         components_size == 1 && chars >= 2;
}

}  // namespace rime::fork_t9
