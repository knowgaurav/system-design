"""Experiment: rebuild a version from revision 0 vs from the nearest snapshot (chapter sections 4.3, 6.2).

Both sides read the same document and the same target version through the real Document Service.
"""

import asyncio
import random
import time

from documents_client import DocumentsClient
from editor_client import EditorClient
from scenario import open_documents, open_editor

from design_google_docs.models import ReconstructedVersion
from design_google_docs.tracing import configure_tracing, new_trace

SEED = 7
EDIT_COUNT = 14
LATENCY_SAMPLES = 20


async def write_seeded_edits(editor: EditorClient) -> None:
    random_source = random.Random(SEED)
    for position in range(EDIT_COUNT):
        await editor.insert(position, random_source.choice("abcdefgh"))
        await editor.wait_for_version(position + 1)


async def measure_rebuild(
    documents: DocumentsClient, document_id: str, use_snapshots: bool
) -> tuple[ReconstructedVersion, float]:
    started = time.perf_counter()
    rebuilt = await documents.view_version(document_id, EDIT_COUNT, use_snapshots)
    for _ in range(LATENCY_SAMPLES - 1):
        await documents.view_version(document_id, EDIT_COUNT, use_snapshots)
    average_ms = (time.perf_counter() - started) * 1000 / LATENCY_SAMPLES
    return rebuilt, average_ms


def print_comparison(
    without: tuple[ReconstructedVersion, float], with_snapshots: tuple[ReconstructedVersion, float]
) -> None:
    full, full_ms = without
    partial, partial_ms = with_snapshots
    print("| Metric | Before: replay from version 0 | After: nearest snapshot |")
    print("|---|---|---|")
    print(
        f"| Seed / edits / target version | {SEED} / {EDIT_COUNT} / {EDIT_COUNT} | {SEED} / {EDIT_COUNT} / {EDIT_COUNT} |"
    )
    print(f"| Starting snapshot version | {full.snapshot_version} | {partial.snapshot_version} |")
    print(f"| Operations replayed | {full.replayed_operations} | {partial.replayed_operations} |")
    print(f"| Average latency over {LATENCY_SAMPLES} calls (ms) | {full_ms:.2f} | {partial_ms:.2f} |")
    print(f"| Rebuilt content | {full.content} | {partial.content} |")


async def main() -> None:
    configure_tracing("experiment_snapshot_replay", "1")
    trace_context = new_trace()
    async with open_documents("alice", trace_context) as alice:
        document_id = await alice.create_document("Snapshot replay")
        async with open_editor(alice, document_id, "1", trace_context) as editor:
            await write_seeded_edits(editor)
        without = await measure_rebuild(alice, document_id, use_snapshots=False)
        with_snapshots = await measure_rebuild(alice, document_id, use_snapshots=True)
    assert without[0].content == with_snapshots[0].content
    print_comparison(without, with_snapshots)


if __name__ == "__main__":
    asyncio.run(main())
