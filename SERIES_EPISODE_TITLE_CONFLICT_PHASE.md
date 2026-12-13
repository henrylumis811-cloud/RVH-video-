# Series Episode Title Conflict Transparency

Equivalent local copies of the same season/episode/range/part identity are still resolved deterministically by the existing quality selector. The selected copy remains the playable representative and no local files are removed.

The grouping engine now retains the distinct, non-empty episode titles found among those equivalent copies. Title comparison normalizes case, accents, punctuation, and spacing without changing the displayed title. When equivalent copies disagree on the episode title, the episode row surfaces a `TITLE MISMATCH` note with the observed title variants. This is a review signal only. No local files are removed, and the feature does not rename files, change series identity, or alter playback history and queues.

Validation: source-level checks and archive integrity checks performed for this phase. Full Android/Compose build requires CI verification.
