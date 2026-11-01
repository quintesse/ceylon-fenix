import ceylon.language { expose=shared, required=formal, overridable=default }

expose interface Sized {
    expose required Integer size;
    expose overridable Boolean empty => size==0;
    expose overridable Integer doubled => size+size;
    expose overridable String caption => "empty=``this.empty``";
    expose Boolean occupied => !empty;
    expose Boolean observed() => this.empty;
    expose String describe() => caption;
    expose Boolean throughMethod => observed();
    expose Sized self() => this;
}
