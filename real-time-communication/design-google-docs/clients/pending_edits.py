"""The client's queue of edits the server has not committed yet (chapter sections 6.1 and 7.1)."""

from dataclasses import dataclass

from design_google_docs.models import Operation
from design_google_docs.operational_transformation import apply_operation, transform_operation
from design_google_docs.tracing import TraceContext


@dataclass(slots=True)
class PendingEdit:
    operation: Operation
    trace_context: TraceContext


class PendingEdits:
    def __init__(self) -> None:
        self.edits: list[PendingEdit] = []

    def __len__(self) -> int:
        return len(self.edits)

    def add(self, operation: Operation, trace_context: TraceContext) -> None:
        self.edits.append(PendingEdit(operation, trace_context))

    def oldest(self) -> PendingEdit:
        return self.edits[0]

    def remove_oldest(self) -> None:
        self.edits.pop(0)

    def apply_to(self, confirmed_content: str) -> str:
        """Local echo: what the user sees is the confirmed content plus every pending edit."""
        shown = confirmed_content
        for edit in self.edits:
            shown = apply_operation(shown, edit.operation)
        return shown

    def rebase_over(self, remote: Operation) -> None:
        """Transform each pending edit and the remote operation over each other, one pair at a time."""
        for edit in self.edits:
            local = edit.operation
            edit.operation = transform_operation(local, remote, earlier_goes_first=True)
            remote = transform_operation(remote, local, earlier_goes_first=False)
