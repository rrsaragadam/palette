create or replace function public.search_clothing_items_by_target_color(
    p_profile_id uuid,
    p_category text,
    p_target_r integer,
    p_target_g integer,
    p_target_b integer,
    p_limit integer default 20,
    p_offset integer default 0
)
returns table (
    id uuid,
    profile_id uuid,
    category text,
    img_url text,
    prim_colour_hex text,
    color_cube text,
    is_favourite boolean,
    updated_at timestamptz,
    metadata jsonb
)
language sql
stable
as $$
    with ranked_items as (
        select
            ci.id,
            ci.profile_id,
            ci.category,
            ci.img_url,
            ci.prim_colour_hex,
            ci.color_cube,
            ci.is_favourite,
            ci.updated_at,
            ci.metadata,
            (
                power(split_part(trim(both '()' from ci.color_cube), ',', 1)::integer - p_target_r, 2) +
                power(split_part(trim(both '()' from ci.color_cube), ',', 2)::integer - p_target_g, 2) +
                power(split_part(trim(both '()' from ci.color_cube), ',', 3)::integer - p_target_b, 2)
            ) as distance_score
        from public.clothing_items ci
        where ci.profile_id = p_profile_id
          and ci.category = p_category
          and ci.color_cube is not null
    )
    select
        id,
        profile_id,
        category,
        img_url,
        prim_colour_hex,
        color_cube,
        is_favourite,
        updated_at,
        metadata
    from ranked_items
    order by distance_score asc, updated_at desc nulls last
    limit p_limit
    offset p_offset;
$$;