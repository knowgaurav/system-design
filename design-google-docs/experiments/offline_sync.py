"""Experiment: replace the server state with the offline copy vs rebase the offline edits (chapter section 7.1).

Both sides start from the same document, the same seeded online edits, and the same two offline edits.
The "before" result is computed from the offline copy alone; only the "after" result touches the services.
"""

import asyncio
import random

from documents_client import DocumentsClient
from editor_client import EditorClient
from scenario import create_document_with_text, open_documents, open_editor

from design_google_docs.models import Permission
from design_google_docs.tracing import TraceContext, configure_tracing, new_trace

SEED = 7
ONLINE_EDIT_COUNT = 10


async def write_seeded_online_edits(bob_editor: EditorClient) -> list[str]:
    random_source = random.Random(SEED)
    written: list[str] = []
    for edit_number in range(ONLINE_EDIT_COUNT):
        text = f"[{random_source.choice('abcdefgh')}{edit_number}]"
        await bob_editor.insert(1 + len("".join(written)), text)
        await bob_editor.wait_for_version(edit_number + 2)
        written.append(text)
    return written


async def run_offline_session(
    alice: DocumentsClient, bob: DocumentsClient, trace_context: TraceContext
) -> tuple[str, str, list[str]]:
    collaborators = {"bob": Permission.EDITOR}
    document_id = await create_document_with_text(alice, "Offline", "BC", collaborators, trace_context)
    async with open_editor(alice, document_id, "1", trace_context) as alice_editor:
        async with open_editor(bob, document_id, "2", trace_context) as bob_editor:
            await alice_editor.disconnect()
            await alice_editor.insert(0, "A")
            await alice_editor.insert(3, "D")
            offline_copy = alice_editor.content
            written = await write_seeded_online_edits(bob_editor)
            await alice_editor.connect()
            await alice_editor.wait_for_version(ONLINE_EDIT_COUNT + 3)
            return offline_copy, alice_editor.content, written


def print_comparison(offline_copy: str, rebased: str, written: list[str]) -> None:
    kept_by_overwrite = sum(text in offline_copy for text in written)
    kept_by_rebase = sum(text in rebased for text in written)
    print("| Metric | Before: offline copy replaces server | After: offline edits rebased |")
    print("|---|---|---|")
    print(
        f"| Seed / online edits / offline edits | {SEED} / {ONLINE_EDIT_COUNT} / 2 | {SEED} / {ONLINE_EDIT_COUNT} / 2 |"
    )
    print(f"| Online edits kept | {kept_by_overwrite}/{ONLINE_EDIT_COUNT} | {kept_by_rebase}/{ONLINE_EDIT_COUNT} |")
    print(f"| Final document | {offline_copy} | {rebased} |")


async def main() -> None:
    configure_tracing("experiment_offline_sync", "1")
    trace_context = new_trace()
    async with open_documents("alice", trace_context) as alice, open_documents("bob", trace_context) as bob:
        offline_copy, rebased, written = await run_offline_session(alice, bob, trace_context)
    print_comparison(offline_copy, rebased, written)


if __name__ == "__main__":
    asyncio.run(main())
