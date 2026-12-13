# 0022 A trader needs trade data

## Context

A trader citizen shows offers from a vanilla villager with a trader profession. The rule before this decision was that any citizen except a nitwit could fill a trader slot. A citizen with no trade data had a trader job and nothing to sell.

## Decision

A citizen can have the TRADER job only if the citizen has trade data. Trade data comes from a vanilla villager with a trader profession and offers, at conversion. The check is `JobAssigner.allowed`. It applies to the job targets and to a job override. A nitwit never has trade data, so the nitwit rule stays true.

## Consequences

- A TRADER slot stays empty when no citizen has trade data.
- A job override to TRADER for a citizen with no trade data is refused with the message "Only a citizen with trade offers can be a trader".
- A citizen who is a trader with trade data keeps the job.
