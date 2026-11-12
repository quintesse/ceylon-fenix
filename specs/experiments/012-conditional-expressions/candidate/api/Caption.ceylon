shared interface Caption {
    shared formal String? text();
    shared default String caption
            => if (exists s = text()) then s else "missing";
    shared Integer score(Boolean ok) => ok then 7 else 9;
}
