import type { KeyboardEvent } from "react";
import { useMutation } from "@tanstack/react-query";
import { geocodingService } from "@/services/api/geocodingService";
import { Button } from "@/components/ui/button";
import { AttributionNotice } from "@/components/common/AttributionNotice";
import type { AddressCandidate, GeocodePurpose } from "@/types/geocoding";

export interface AddressPickerProps {
  /** LISTING_LOCATION for a provider's collection point, SEARCH_ORIGIN for a consumer's search origin. */
  purpose: GeocodePurpose;
  inputId: string;
  inputLabel: string;
  placeholder?: string;
  /** The typed address. The parent owns it so it can also save it (listing form) or ignore it (search). */
  query: string;
  onQueryChange: (value: string) => void;
  /** Called when the user picks a candidate. */
  onConfirm: (candidate: AddressCandidate) => void;
  /** Called when a confirmed address is edited or changed, so the parent can drop the confirmed position. */
  onReset: () => void;
  /** Label of the confirmed address, or null when nothing is confirmed. */
  confirmedLabel: string | null;
}

/**
 * Type an address, press "Find address", pick a candidate. The provider is called once per click
 * and never while typing. Nothing is saved here; the parent decides what to do with the choice.
 */
export function AddressPicker({
  purpose,
  inputId,
  inputLabel,
  placeholder,
  query,
  onQueryChange,
  onConfirm,
  onReset,
  confirmedLabel,
}: AddressPickerProps) {
  const search = useMutation({
    mutationFn: (text: string) => geocodingService.search(text, purpose),
  });

  const trimmed = query.trim();

  function findAddress() {
    if (!trimmed || search.isPending) return;
    search.mutate(trimmed);
  }

  function handleKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    // Enter must search, not submit a surrounding form
    if (event.key === "Enter") {
      event.preventDefault();
      findAddress();
    }
  }

  function handleChange(value: string) {
    if (confirmedLabel) {
      onReset();
    }
    onQueryChange(value);
  }

  const candidates = search.data?.candidates;

  return (
    <div className="space-y-2">
      <label htmlFor={inputId} className="block text-sm font-medium text-gray-700">
        {inputLabel}
      </label>
      <div className="flex gap-2">
        <input
          id={inputId}
          type="text"
          value={query}
          onChange={(e) => handleChange(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={placeholder}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
        />
        <Button type="button" variant="outline" onClick={findAddress} disabled={!trimmed || search.isPending}>
          {search.isPending ? "Searching…" : "Find address"}
        </Button>
      </div>

      {confirmedLabel && (
        <p className="rounded border border-green-200 bg-green-50 p-2 text-sm text-green-800">
          Location confirmed: {confirmedLabel}
        </p>
      )}

      {search.isError && (
        <p role="alert" className="text-sm text-red-600">
          {(search.error as Error).message || "Address search failed. Please try again."}
        </p>
      )}

      {!confirmedLabel && candidates && candidates.length === 0 && (
        <p className="text-sm text-gray-600">
          No matching address found. Check the spelling or try a shorter address.
        </p>
      )}

      {!confirmedLabel && candidates && candidates.length > 0 && (
        <ul aria-label="Address candidates" className="divide-y rounded-md border bg-white">
          {candidates.map((candidate, index) => (
            <li key={`${candidate.label}-${index}`} className="flex items-start justify-between gap-3 p-3 text-sm">
              <div>
                <p className="font-medium text-gray-900">{candidate.label}</p>
                {candidate.lowConfidence && (
                  <p className="mt-1 text-xs text-orange-700">
                    Low confidence match. Check that this is the right address before using it.
                  </p>
                )}
              </div>
              <Button type="button" size="sm" onClick={() => onConfirm(candidate)}>
                Use this location
              </Button>
            </li>
          ))}
        </ul>
      )}

      <AttributionNotice />
    </div>
  );
}
