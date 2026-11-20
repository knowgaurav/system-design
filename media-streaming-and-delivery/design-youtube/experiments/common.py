"""Small comparison-table helpers shared by the chapter experiments."""

from collections.abc import Sequence


def selected_arms(mode: str, choices: Sequence[str]) -> Sequence[str]:
    if mode == "both":
        return choices
    return [mode]


def print_table(headers: list[str], rows: list[list[str]]) -> None:
    widths = [len(header) for header in headers]
    for row in rows:
        for column, value in enumerate(row):
            widths[column] = max(widths[column], len(value))
    print(" | ".join(header.ljust(widths[column]) for column, header in enumerate(headers)))
    print("-+-".join("-" * width for width in widths))
    for row in rows:
        print(" | ".join(value.ljust(widths[column]) for column, value in enumerate(row)))
