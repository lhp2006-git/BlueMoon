package com.bluemoon.parcel.repository;

import com.bluemoon.parcel.entity.ParcelEvent;
import org.springframework.data.repository.Repository;
import java.util.List;

public interface ParcelEventRepository extends Repository<ParcelEvent, Long> {
    ParcelEvent save(ParcelEvent event);
    List<ParcelEvent> findByParcelIdOrderByOccurredAtAscIdAsc(Long parcelId);
}
